package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class EvasoftRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para acceder a Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun employeesCol(uid: String) = userDoc(uid).collection("employees")
    private fun goalsCol(uid: String) = userDoc(uid).collection("goals")
    private fun foliosCol(uid: String) = userDoc(uid).collection("folios")
    private fun directoryUsersCol(uid: String) = userDoc(uid).collection("directoryUsers")

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Workspace Profile ---
    suspend fun ensureWorkspaceProfile(
        displayName: String,
        email: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("Usuario no autenticado.")
        )
        val path = "users/$uid"
        return try {
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            val cleanName = displayName.trim().ifBlank { "Administrador Evasoft" }.take(80)
            val cleanEmail = email.trim().ifBlank { "admin@grupoevasoft.mx" }.take(120)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "companyName" to "Grupo Evasoft",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "email" to cleanEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun configureSuperAdmin(
        adminName: String,
        adminEmail: String,
        passwordHash: String,
        passwordSalt: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("Usuario no autenticado.")
        )
        val path = "users/$uid"
        return try {
            val cleanName = adminName.trim().take(100)
            val cleanEmail = adminEmail.trim().lowercase().take(120)
            require(cleanName.length >= 2) { "El nombre del Súper Administrador debe tener al menos 2 caracteres." }
            require(cleanEmail.length >= 3) { "Ingresa un correo o usuario válido." }
            require(passwordHash.isNotBlank() && passwordHash.length <= 256) { "Hash inválido." }
            require(passwordSalt.isNotBlank() && passwordSalt.length <= 128) { "Salt inválido." }

            userDoc(uid).update(
                mapOf(
                    "superAdminName" to cleanName,
                    "superAdminEmail" to cleanEmail,
                    "superAdminPasswordHash" to passwordHash,
                    "superAdminPasswordSalt" to passwordSalt,
                    "privateModeEnabled" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeWorkspaceProfile(): Flow<WorkspaceProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            WorkspaceProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    // --- Employees ---
    fun observeEmployees(): Flow<List<Employee>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/employees"
        emitAll(
            employeesCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Employee::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.fullName.lowercase() }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveEmployee(
        existingId: String?,
        code: String,
        fullName: String,
        roleTitle: String,
        department: String,
        email: String?,
        phone: String?,
        active: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/employees"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim().take(30)
            val cleanName = fullName.trim().take(100)
            val cleanRole = roleTitle.trim().take(80)
            val cleanDept = department.trim().take(60)
            require(cleanCode.isNotEmpty()) { "La clave de empleado es obligatoria." }
            require(cleanName.length >= 2) { "El nombre debe tener al menos 2 caracteres." }
            require(cleanRole.isNotEmpty()) { "El puesto es obligatorio." }
            require(cleanDept.isNotEmpty()) { "El área es obligatoria." }

            val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            val cleanPhone = phone?.trim()?.takeIf { it.isNotEmpty() }?.take(40)

            if (existingId.isNullOrBlank()) {
                val docRef = employeesCol(uid).document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "code" to cleanCode,
                    "fullName" to cleanName,
                    "roleTitle" to cleanRole,
                    "department" to cleanDept,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = employeesCol(uid).document(existingId)
                path = docRef.path
                val updateMap = mapOf(
                    "code" to cleanCode,
                    "fullName" to cleanName,
                    "roleTitle" to cleanRole,
                    "department" to cleanDept,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun toggleEmployeeActive(employeeId: String, active: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/employees/$employeeId"
        return try {
            val uid = requireUserId()
            val docRef = employeesCol(uid).document(employeeId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployee(employeeId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/employees/$employeeId"
        return try {
            val uid = requireUserId()
            val docRef = employeesCol(uid).document(employeeId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Goals ---
    fun observeGoals(): Flow<List<Goal>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/goals"
        emitAll(
            goalsCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Goal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveGoal(
        existingId: String?,
        title: String,
        department: String,
        targetValue: Double,
        currentValue: Double,
        unit: String,
        dueDate: String?,
        status: GoalStatus,
        notes: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/goals"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanDept = department.trim().take(60)
            val cleanUnit = unit.trim().take(30)
            require(cleanTitle.length >= 2) { "El título debe tener al menos 2 caracteres." }
            require(cleanDept.isNotEmpty()) { "El área es obligatoria." }
            require(targetValue > 0.0 && targetValue <= 1_000_000_000.0) { "La meta objetivo debe ser mayor a 0." }
            require(currentValue >= 0.0 && currentValue <= 1_000_000_000.0) { "El avance no puede ser negativo." }
            require(cleanUnit.isNotEmpty()) { "La unidad es obligatoria." }

            val cleanDueDate = dueDate?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            val resolvedStatus = if (currentValue >= targetValue && status == GoalStatus.ACTIVA) {
                GoalStatus.COMPLETADA
            } else {
                status
            }

            if (existingId.isNullOrBlank()) {
                val docRef = goalsCol(uid).document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "department" to cleanDept,
                    "targetValue" to targetValue,
                    "currentValue" to currentValue,
                    "unit" to cleanUnit,
                    "dueDate" to cleanDueDate,
                    "status" to resolvedStatus.name,
                    "notes" to cleanNotes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = goalsCol(uid).document(existingId)
                path = docRef.path
                val updateMap = mapOf(
                    "title" to cleanTitle,
                    "department" to cleanDept,
                    "targetValue" to targetValue,
                    "currentValue" to currentValue,
                    "unit" to cleanUnit,
                    "dueDate" to cleanDueDate,
                    "status" to resolvedStatus.name,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun updateGoalProgress(
        goalId: String,
        newValue: Double,
        newStatus: GoalStatus
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/goals/$goalId"
        return try {
            val uid = requireUserId()
            val clamped = newValue.coerceIn(0.0, 1_000_000_000.0)
            val docRef = goalsCol(uid).document(goalId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "currentValue" to clamped,
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/goals/$goalId"
        return try {
            val uid = requireUserId()
            val docRef = goalsCol(uid).document(goalId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Folios ---
    fun observeFolios(): Flow<List<Folio>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/folios"
        emitAll(
            foliosCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Folio::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveFolio(
        existingId: String?,
        folioNumber: String?,
        title: String,
        category: String,
        assignedTo: String?,
        amount: Double,
        status: FolioStatus,
        notes: String?,
        photoBase64: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/folios"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanCategory = category.trim().take(60)
            require(cleanTitle.length >= 2) { "El concepto debe tener al menos 2 caracteres." }
            require(cleanCategory.isNotEmpty()) { "La categoría es obligatoria." }
            require(amount >= 0.0 && amount <= 1_000_000_000.0) { "El monto debe ser mayor o igual a 0." }
            require((photoBase64?.length ?: 0) <= 120_000) { "La imagen comprimida excede el límite permitido." }

            val cleanAssigned = assignedTo?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            val cleanPhoto = photoBase64?.takeIf { it.isNotBlank() }

            if (existingId.isNullOrBlank()) {
                val docRef = foliosCol(uid).document()
                path = docRef.path
                val year = Calendar.getInstance().get(Calendar.YEAR)
                val suffix = (System.currentTimeMillis() % 10000).toString().padStart(4, '0')
                val generatedNumber = folioNumber?.trim()?.takeIf { it.length >= 2 }
                    ?.take(40) ?: "EV-$year-$suffix"

                val payload = mapOf(
                    "userId" to uid,
                    "folioNumber" to generatedNumber,
                    "title" to cleanTitle,
                    "category" to cleanCategory,
                    "assignedTo" to cleanAssigned,
                    "amount" to amount,
                    "status" to status.name,
                    "notes" to cleanNotes,
                    "photoBase64" to cleanPhoto,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = foliosCol(uid).document(existingId)
                path = docRef.path
                val updateMap = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "category" to cleanCategory,
                    "amount" to amount,
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanAssigned != null) updateMap["assignedTo"] = cleanAssigned
                else updateMap["assignedTo"] = FieldValue.delete()
                if (cleanNotes != null) updateMap["notes"] = cleanNotes
                else updateMap["notes"] = FieldValue.delete()
                if (cleanPhoto != null) updateMap["photoBase64"] = cleanPhoto
                else updateMap["photoBase64"] = FieldValue.delete()
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun updateFolioStatus(folioId: String, status: FolioStatus): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/folios/$folioId"
        return try {
            val uid = requireUserId()
            val docRef = foliosCol(uid).document(folioId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFolio(folioId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/folios/$folioId"
        return try {
            val uid = requireUserId()
            val docRef = foliosCol(uid).document(folioId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Directory Users ---
    fun observeDirectoryUsers(): Flow<List<DirectoryUser>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/directoryUsers"
        emitAll(
            directoryUsersCol(uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DirectoryUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.fullName.lowercase() }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveDirectoryUser(
        existingId: String?,
        fullName: String,
        username: String?,
        email: String,
        accessRole: AccessRole,
        department: String,
        active: Boolean,
        passwordHash: String? = null,
        passwordSalt: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/directoryUsers"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(100)
            val cleanUsername = username?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }?.take(60)
            val cleanEmail = email.trim().lowercase().take(120)
            val cleanDept = department.trim().take(60)
            require(cleanName.length >= 2) { "El nombre debe tener al menos 2 caracteres." }
            require(cleanEmail.length >= 3 && cleanEmail.contains("@")) { "Ingresa un correo válido." }
            require(cleanDept.isNotEmpty()) { "El área es obligatoria." }
            require((passwordHash?.length ?: 0) <= 256) { "Hash de contraseña inválido." }
            require((passwordSalt?.length ?: 0) <= 128) { "Salt inválido." }

            if (existingId.isNullOrBlank()) {
                val docRef = directoryUsersCol(uid).document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "username" to cleanUsername,
                    "email" to cleanEmail,
                    "accessRole" to accessRole.name,
                    "department" to cleanDept,
                    "passwordHash" to passwordHash,
                    "passwordSalt" to passwordSalt,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = directoryUsersCol(uid).document(existingId)
                path = docRef.path
                val updateMap = mutableMapOf<String, Any>(
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "accessRole" to accessRole.name,
                    "department" to cleanDept,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanUsername != null) updateMap["username"] = cleanUsername
                else updateMap["username"] = FieldValue.delete()
                if (!passwordHash.isNullOrBlank() && !passwordSalt.isNullOrBlank()) {
                    updateMap["passwordHash"] = passwordHash
                    updateMap["passwordSalt"] = passwordSalt
                }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun toggleDirectoryUserActive(userIdDoc: String, active: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/directoryUsers/$userIdDoc"
        return try {
            val uid = requireUserId()
            val docRef = directoryUsersCol(uid).document(userIdDoc)
            path = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectoryUser(userIdDoc: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/directoryUsers/$userIdDoc"
        return try {
            val uid = requireUserId()
            val docRef = directoryUsersCol(uid).document(userIdDoc)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Seed initial sample dataset (triggered explicitly by user button) ---
    suspend fun seedInitialData(adminName: String, adminEmail: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Inicia sesión primero."))
        val path = "users/$uid (seedBatch)"
        return try {
            val batch = db.batch()
            val ts = FieldValue.serverTimestamp()

            // Employees
            val seedEmployees = listOf(
                Triple("EMP-001", "Carlos Méndez Ruiz", Pair("Coordinador Operativo", "Operaciones")),
                Triple("EMP-002", "Mariana Torres Vega", Pair("Contadora General", "Administración")),
                Triple("EMP-003", "Jorge Herrera Cruz", Pair("Especialista de Soporte", "Soporte TI")),
                Triple("EMP-004", "Sofía Navarro León", Pair("Ejecutiva de Compras", "Compras"))
            )
            seedEmployees.forEachIndexed { idx, (code, name, roleDept) ->
                val ref = employeesCol(uid).document("seed_emp_${idx + 1}")
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "code" to code,
                        "fullName" to name,
                        "roleTitle" to roleDept.first,
                        "department" to roleDept.second,
                        "email" to "${name.lowercase().substringBefore(" ")}@grupoevasoft.mx",
                        "phone" to "961${100 + idx}482${idx + 1}",
                        "active" to true,
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                )
            }

            // Goals
            val goalsData = listOf(
                Triple("Reducción de tiempos de folio", 90.0, 68.0),
                Triple("Cierre de auditoría Q4", 100.0, 82.0),
                Triple("Cumplimiento SLA soporte", 98.0, 98.0)
            )
            val goalDepts = listOf("Operaciones", "Administración", "Soporte TI")
            val goalNotes = listOf(
                "Optimizar validaciones entre compras y dirección.",
                "Documentación digitalizada en nube al día.",
                "Meta trimestral superada por equipo técnico."
            )
            goalsData.forEachIndexed { idx, (title, target, current) ->
                val ref = goalsCol(uid).document("seed_goal_${idx + 1}")
                val st = if (current >= target) GoalStatus.COMPLETADA.name else GoalStatus.ACTIVA.name
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "title" to title,
                        "department" to goalDepts[idx],
                        "targetValue" to target,
                        "currentValue" to current,
                        "unit" to "%",
                        "dueDate" to "2026-12-31",
                        "status" to st,
                        "notes" to goalNotes[idx],
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                )
            }

            // Folios
            val foliosSeed = listOf(
                Triple("EV-2026-0101", "Mantenimiento preventivo servidores", 12500.0),
                Triple("EV-2026-0102", "Insumos papelería y oficina", 3420.50),
                Triple("EV-2026-0103", "Renovación licencias operativas", 18900.0),
                Triple("EV-2026-0104", "Viáticos visita sucursal Tapachula", 4750.0)
            )
            val folioCats = listOf("Soporte", "Administración", "Compras", "Operaciones")
            val folioAssignees = listOf(
                "Jorge Herrera Cruz",
                "Mariana Torres Vega",
                "Sofía Navarro León",
                "Carlos Méndez Ruiz"
            )
            val folioStatuses = listOf(
                FolioStatus.APROBADO.name,
                FolioStatus.PENDIENTE.name,
                FolioStatus.EN_REVISION.name,
                FolioStatus.PENDIENTE.name
            )
            foliosSeed.forEachIndexed { idx, (num, title, amount) ->
                val ref = foliosCol(uid).document("seed_folio_${idx + 1}")
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "folioNumber" to num,
                        "title" to title,
                        "category" to folioCats[idx],
                        "assignedTo" to folioAssignees[idx],
                        "amount" to amount,
                        "status" to folioStatuses[idx],
                        "notes" to "Registro inicial cargado desde sincronización rápida.",
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                )
            }

            // Directory Users
            val dirUsers = listOf(
                Triple(adminName.ifBlank { "Súper Administrador" }, adminEmail.ifBlank { "admin@grupoevasoft.mx" }, AccessRole.SUPER_ADMIN.name),
                Triple("Carlos Méndez Ruiz", "carlos@grupoevasoft.mx", AccessRole.SUPERVISOR.name),
                Triple("Mariana Torres Vega", "mariana@grupoevasoft.mx", AccessRole.ADMIN.name)
            )
            val dirDepts = listOf("Dirección", "Operaciones", "Administración")
            dirUsers.forEachIndexed { idx, (name, email, role) ->
                val ref = directoryUsersCol(uid).document("seed_dir_${idx + 1}")
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "fullName" to name.take(100),
                        "email" to email.take(120),
                        "accessRole" to role,
                        "department" to dirDepts[idx],
                        "active" to true,
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
