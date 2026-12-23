package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val AUTH_TAG = "Auth"

data class AuthDiagnosticError(
    val message: String,
    val sha1Fingerprint: String? = null,
    val detail: String? = null
)

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val pkgName = context.packageName
        val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return null
            val sigs = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
            sigs.firstOrNull()?.toByteArray()
        } else {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null

        val md = MessageDigest.getInstance("SHA-1")
        md.digest(certBytes).joinToString(":") { "%02X".format(it) }
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Unable to read APK SHA-1: ${e.message}")
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthDiagnosticError) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError(AuthDiagnosticError("No se encontró el contexto de Activity para iniciar sesión."))
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError(
            AuthDiagnosticError(
                message = "Falta la configuración de Firebase (google-services.json / default_web_client_id).",
                sha1Fingerprint = getAppSigningSha1(context)
            )
        )
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onAuthError(
                    AuthDiagnosticError(
                        message = "Tipo de credencial inesperado.",
                        detail = credential.javaClass.simpleName
                    )
                )
            }
        } catch (e: GetCredentialCancellationException) {
            val raw = e.message.orEmpty()
            Log.w(AUTH_TAG, "Google Sign-In cancelled: $raw", e)
            val looksLikeConfigError = raw.contains("28444") ||
                raw.contains("DEVELOPER", ignoreCase = true) ||
                raw.contains("console", ignoreCase = true) ||
                raw.contains("10:", ignoreCase = true) ||
                raw.contains("reauth", ignoreCase = true)
            if (looksLikeConfigError) {
                onAuthError(
                    AuthDiagnosticError(
                        message = "Google rechazó la firma (SHA-1) de este APK. Registra esta huella en Firebase Console:",
                        sha1Fingerprint = getAppSigningSha1(context),
                        detail = raw.ifBlank { e.javaClass.simpleName }
                    )
                )
            } else {
                onAuthCancelled()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.e(AUTH_TAG, "No credential available", e)
            onAuthError(
                AuthDiagnosticError(
                    message = "No se encontró una cuenta de Google disponible o la firma SHA-1 de este APK no coincide con Firebase.",
                    sha1Fingerprint = getAppSigningSha1(context),
                    detail = e.message ?: e.javaClass.simpleName
                )
            )
        } catch (e: GetCredentialException) {
            val raw = e.message.orEmpty()
            Log.e(AUTH_TAG, "GetCredentialException: ${e.type} - $raw", e)
            val isSha1OrConfig = raw.contains("28444") ||
                raw.contains("10", ignoreCase = true) ||
                raw.contains("DEVELOPER", ignoreCase = true) ||
                raw.contains("console", ignoreCase = true) ||
                raw.contains("reauth", ignoreCase = true)
            val friendly = when {
                isSha1OrConfig ->
                    "Google rechazó la firma (SHA-1) de este APK. Registra esta huella en Firebase Console (Configuración del proyecto → Android):"
                raw.contains("network", ignoreCase = true) ->
                    "Sin conexión a internet. Verifica tu red e intenta de nuevo."
                else ->
                    "No se pudo completar el inicio de sesión con Google."
            }
            onAuthError(
                AuthDiagnosticError(
                    message = friendly,
                    sha1Fingerprint = getAppSigningSha1(context),
                    detail = "${e.type}: ${raw.ifBlank { e.javaClass.simpleName }}"
                )
            )
        } catch (e: Exception) {
            val raw = e.localizedMessage.orEmpty()
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(
                AuthDiagnosticError(
                    message = when {
                        raw.contains("network", ignoreCase = true) ->
                            "Sin conexión a internet. Verifica tu red e intenta de nuevo."
                        raw.contains("DEVELOPER", ignoreCase = true) || raw.contains("28444") || raw.contains("SHA", ignoreCase = true) ->
                            "Error de firma SHA-1 en Firebase. Registra esta huella en Firebase Console:"
                        else ->
                            raw.ifBlank { "No se pudo iniciar sesión con Google." }
                    },
                    sha1Fingerprint = getAppSigningSha1(context),
                    detail = "${e.javaClass.simpleName}: ${raw.take(180)}"
                )
            )
        }
    }
}

fun performSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
