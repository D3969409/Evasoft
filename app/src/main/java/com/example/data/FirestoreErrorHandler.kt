package com.example.data

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String
) {
    val auth = FirebaseAuth.getInstance()
    val user = auth.currentUser
    val code = (error as? FirebaseFirestoreException)?.code?.name ?: error.javaClass.simpleName
    Log.e(
        "FirestoreError",
        "op=$operationType path=$path code=$code uid=${user?.uid ?: "none"} email=${user?.email ?: "none"} msg=${error.message}",
        error
    )
}

fun friendlyFirestoreMessage(error: Throwable): String {
    return when {
        error is FirebaseFirestoreException && error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Acceso denegado: tu cuenta no tiene permiso para realizar esta acción."
        error is FirebaseFirestoreException && error.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
            error is FirebaseNetworkException ->
            "Sin conexión con Firebase Firestore. Verifica tu internet e intenta nuevamente."
        error is IllegalArgumentException ->
            error.localizedMessage ?: "Revisa los datos ingresados."
        else ->
            error.localizedMessage ?: "Ocurrió un error al sincronizar con la nube."
    }
}
