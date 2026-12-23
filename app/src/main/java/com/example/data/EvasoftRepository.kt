package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.UUID

class EvasoftRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val workspaceRef get() = db.collection("workspaces").document(WORKSPACE_DOC_ID)
    private val allowedEmailsCol get() = workspaceRef.collection("allowedEmails")
    private val employeesCol get() = workspaceRef.collection("employees")
    private val goalsCol get() = workspaceRef.collection("goals")
    private val foliosCol get() = workspaceRef.collection("folios")
    private val directoryUsersCol get() = workspaceRef.collection("directoryUsers")

    private val emailRegex = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$")

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Inicia sesión con Google primero.")

    private fun normalizeEmail(raw: String?): String? {
        val clean = raw?.trim()?.lowercase().orEmpty()
        return clean.takeIf { it.length in 3..120 && emailRegex.matches(it) }
    }

    // --- Access Verification (Super Admin OR Active Employee Allowlist) ---
    suspend fun verifyCurrentUserAccess(): AccessCheckState {
        val user = auth.currentUser
            ?: return AccessCheckState.Denied("", "Inicia sesión con Google para continuar.")
        val email = user.email?.trim()?.lowercase().orEmpty()
        if (email.isEmpty()) {
            return AccessCheckState.Denied("", "No se pudo verificar el correo de tu cuenta de Google.")
        }
        if (!user.isEmailVerified) {
            return AccessCheckState.Denied(
                email,
                "Tu correo de Google debe estar verificado para ingresar."
            )
        }

        if (email == SUPER_ADMIN_EMAIL) {
            // Ensure workspace metadata exists (ignore error if offline)
            ensureWorkspaceMeta()
            return AccessCheckState.Authorized(
                ActiveMemberSession(
                    uid = user.uid,
                    displayName = user.displayName?.ifBlank { "Súper Administrador" } ?: "Súper Administrador",
                    email = email,
                    role = AccessRole.SUPER_ADMIN,
                    isSuperAdmin = true
                )
            )
        }

        return try {
            val path = allowedEmailsCol.document(email).path
            val snap = allowedEmailsCol.document(email).get().await()
            if (!snap.exists()) {
                AccessCheckState.Denied(
                    email,
                    "Tu correo no está registrado en la base de datos de empleados de Grupo Evasoft. Pide al Súper Administrador ($SUPER_ADMIN_EMAIL) que agregue tu correo."
                )
            } else {
                val active = snap.getBoolean("active") == true
                if (!active) {
                    AccessCheckState.Denied(
                        email,
                        "Tu acceso como empleado está suspendido temporalmente. Contacta al Súper Administrador."
                    )
                } else {
                    val role = AccessRole.fromRaw(snap.getString("accessRole"))
                    val name = snap.getString("fullName")?.ifBlank { user.displayName ?: email } ?: email
                    AccessCheckState.Authorized(
                        ActiveMemberSession(
                            uid = user.uid,
                            displayName = name,
                            email = email,
                            role = if (role == AccessRole.SUPER_ADMIN) AccessRole.ADMIN else role,
                            isSuperAdmin = false
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, allowedEmailsCol.document(email).path)
            AccessCheckState.Denied(
                email,
                "No se pudo verificar tu acceso en la nube. Revisa tu conexión e intenta de nuevo."
            )
        }
    }

    private suspend fun ensureWorkspaceMeta() {
        val snap = try {
            workspaceRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, workspaceRef.path)
            return
        }
        if (snap.exists()) return

        try {
            val ts = FieldValue.serverTimestamp()
            workspaceRef.set(
                mapOf(
                    "companyName" to "Grupo Evasoft",
                    "superAdminEmail" to SUPER_ADMIN_EMAIL,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, workspaceRef.path)
        }
    }

    suspend fun autoSeedIfEmpty(): Result<Unit> {
        return try {
            val empSnap = employeesCol.limit(1).get().await()
            val goalSnap = goalsCol.limit(1).get().await()
            val folioSnap = foliosCol.limit(1).get().await()
            if (empSnap.isEmpty && goalSnap.isEmpty && folioSnap.isEmpty) {
                seedInitialData()
            } else {
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, workspaceRef.path)
            Result.failure(e)
        }
    }

    // --- Real-time Observers ---
    fun observeEmployees(): Flow<List<Employee>> = callbackFlow {
        val reg: ListenerRegistration = employeesCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, employeesCol.path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeGoals(): Flow<List<Goal>> = callbackFlow {
        val reg: ListenerRegistration = goalsCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, goalsCol.path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Goal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeFolios(): Flow<List<Folio>> = callbackFlow {
        val reg: ListenerRegistration = foliosCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, foliosCol.path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(Folio::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeDirectoryUsers(): Flow<List<DirectoryUser>> = callbackFlow {
        val reg: ListenerRegistration = directoryUsersCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, directoryUsersCol.path)
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(DirectoryUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    // --- Allowlist Synchronization Helper (Super Admin only) ---
    private suspend fun syncAllowedEmail(
        emailRaw: String?,
        previousEmailRaw: String? = null,
        fullName: String,
        role: AccessRole,
        active: Boolean,
        employeeId: String? = null
    ) {
        val prevEmail = normalizeEmail(previousEmailRaw)
        val newEmail = normalizeEmail(emailRaw)
        val effectiveRole = if (role == AccessRole.SUPER_ADMIN) AccessRole.ADMIN.name else role.name

        if (prevEmail != null && prevEmail != newEmail && prevEmail != SUPER_ADMIN_EMAIL) {
            runCatching { allowedEmailsCol.document(prevEmail).delete().await() }
        }
        if (newEmail != null && newEmail != SUPER_ADMIN_EMAIL) {
            val ref = allowedEmailsCol.document(newEmail)
            val snap = ref.get().await()
            val ts = FieldValue.serverTimestamp()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "email" to newEmail,
                    "fullName" to fullName.trim().take(100),
                    "accessRole" to effectiveRole,
                    "active" to active,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
                if (!employeeId.isNullOrBlank()) payload["employeeId"] = employeeId
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "fullName" to fullName.trim().take(100),
                    "accessRole" to effectiveRole,
                    "active" to active,
                    "updatedAt" to ts
                )
                updates["employeeId"] = employeeId?.takeIf { it.isNotBlank() } ?: FieldValue.delete()
                ref.update(updates).await()
            }
        }
    }

    // --- Employees (Super Admin only; syncs allowedEmails automatically!) ---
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
        var path = employeesCol.path
        return try {
            val uid = requireUid()
            val cleanCode = code.trim().uppercase().take(30)
            val cleanName = fullName.trim().take(100)
            val cleanRole = roleTitle.trim().take(80)
            val cleanDept = department.trim().take(60)
            val cleanEmail = email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }?.take(120)
            val cleanPhone = phone?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
            require(cleanCode.isNotEmpty() && cleanName.length >= 2 && cleanRole.isNotEmpty() && cleanDept.isNotEmpty()) {
                "Completa los campos obligatorios del empleado."
            }
            if (cleanEmail != null) {
                require(emailRegex.matches(cleanEmail)) {
                    "Ingresa un correo de Google válido para autorizar el acceso."
                }
            }

            val ts = FieldValue.serverTimestamp()
            val targetId = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val docRef = employeesCol.document(targetId)
            path = docRef.path

            val previousEmail: String? = if (existingId.isNullOrBlank()) {
                val payload = mutableMapOf<String, Any>(
                    "code" to cleanCode,
                    "fullName" to cleanName,
                    "roleTitle" to cleanRole,
                    "department" to cleanDept,
                    "active" to active,
                    "createdBy" to uid,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
                if (cleanEmail != null) payload["email"] = cleanEmail
                if (cleanPhone != null) payload["phone"] = cleanPhone
                docRef.set(payload).await()
                null
            } else {
                val prevSnap = docRef.get().await()
                val prevMail = prevSnap.getString("email")
                val updates = mutableMapOf<String, Any>(
                    "code" to cleanCode,
                    "fullName" to cleanName,
                    "roleTitle" to cleanRole,
                    "department" to cleanDept,
                    "active" to active,
                    "updatedAt" to ts
                )
                updates["email"] = cleanEmail ?: FieldValue.delete()
                updates["phone"] = cleanPhone ?: FieldValue.delete()
                docRef.update(updates).await()
                prevMail
            }

            syncAllowedEmail(
                emailRaw = cleanEmail,
                previousEmailRaw = previousEmail,
                fullName = cleanName,
                role = AccessRole.OPERADOR,
                active = active,
                employeeId = targetId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleEmployeeActive(employee: Employee, active: Boolean): Result<Unit> {
        val docRef = employeesCol.document(employee.id)
        return try {
            docRef.update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
            val cleanEmail = normalizeEmail(employee.email)
            if (cleanEmail != null && cleanEmail != SUPER_ADMIN_EMAIL) {
                val allowRef = allowedEmailsCol.document(cleanEmail)
                if (allowRef.get().await().exists()) {
                    allowRef.update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployee(employee: Employee): Result<Unit> {
        val docRef = employeesCol.document(employee.id)
        return try {
            docRef.delete().await()
            val cleanEmail = normalizeEmail(employee.email)
            if (cleanEmail != null && cleanEmail != SUPER_ADMIN_EMAIL) {
                runCatching { allowedEmailsCol.document(cleanEmail).delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Goals / KPIs ---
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
        var path = goalsCol.path
        return try {
            val uid = requireUid()
            val cleanTitle = title.trim().take(120)
            val cleanDept = department.trim().take(60)
            val cleanUnit = unit.trim().ifEmpty { "%" }.take(30)
            require(cleanTitle.length >= 2 && cleanDept.isNotEmpty() && targetValue > 0.0 && currentValue >= 0.0) {
                "Verifica los datos de la meta."
            }
            val cleanDue = dueDate?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            val ts = FieldValue.serverTimestamp()

            if (existingId.isNullOrBlank()) {
                val docRef = goalsCol.document(UUID.randomUUID().toString())
                path = docRef.path
                val payload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "department" to cleanDept,
                    "targetValue" to targetValue,
                    "currentValue" to currentValue,
                    "unit" to cleanUnit,
                    "status" to status.name,
                    "createdBy" to uid,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
                if (cleanDue != null) payload["dueDate"] = cleanDue
                if (cleanNotes != null) payload["notes"] = cleanNotes
                docRef.set(payload).await()
            } else {
                val docRef = goalsCol.document(existingId)
                path = docRef.path
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "department" to cleanDept,
                    "targetValue" to targetValue,
                    "currentValue" to currentValue,
                    "unit" to cleanUnit,
                    "status" to status.name,
                    "updatedAt" to ts
                )
                updates["dueDate"] = cleanDue ?: FieldValue.delete()
                updates["notes"] = cleanNotes ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGoalProgress(goalId: String, currentValue: Double, status: GoalStatus): Result<Unit> {
        val docRef = goalsCol.document(goalId)
        return try {
            docRef.update(
                mapOf(
                    "currentValue" to currentValue.coerceAtLeast(0.0),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        val docRef = goalsCol.document(goalId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Operational Folios ---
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
        var path = foliosCol.path
        return try {
            val uid = requireUid()
            val year = Calendar.getInstance().get(Calendar.YEAR)
            val cleanNumber = folioNumber?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(40)
                ?: "EV-$year-${(1000..9999).random()}"
            val cleanTitle = title.trim().take(140)
            val cleanCat = category.trim().take(60)
            require(cleanTitle.length >= 2 && cleanCat.isNotEmpty() && amount >= 0.0) {
                "Verifica los campos obligatorios del folio."
            }
            val cleanPhoto = photoBase64?.takeIf { it.isNotBlank() }
            require(cleanPhoto == null || cleanPhoto.length <= 120_000) {
                "La foto comprimida excede el límite permitido."
            }
            val cleanAssigned = assignedTo?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            val ts = FieldValue.serverTimestamp()

            if (existingId.isNullOrBlank()) {
                val docRef = foliosCol.document(UUID.randomUUID().toString())
                path = docRef.path
                val payload = mutableMapOf<String, Any>(
                    "folioNumber" to cleanNumber,
                    "title" to cleanTitle,
                    "category" to cleanCat,
                    "amount" to amount,
                    "status" to status.name,
                    "createdBy" to uid,
                    "createdAt" to ts,
                    "updatedAt" to ts
                )
                if (cleanAssigned != null) payload["assignedTo"] = cleanAssigned
                if (cleanNotes != null) payload["notes"] = cleanNotes
                if (cleanPhoto != null) payload["photoBase64"] = cleanPhoto
                docRef.set(payload).await()
            } else {
                val docRef = foliosCol.document(existingId)
                path = docRef.path
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "category" to cleanCat,
                    "amount" to amount,
                    "status" to status.name,
                    "updatedAt" to ts
                )
                updates["assignedTo"] = cleanAssigned ?: FieldValue.delete()
                updates["notes"] = cleanNotes ?: FieldValue.delete()
                updates["photoBase64"] = cleanPhoto ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFolioStatus(folioId: String, status: FolioStatus): Result<Unit> {
        val docRef = foliosCol.document(folioId)
        return try {
            docRef.update(mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFolio(folioId: String): Result<Unit> {
        val docRef = foliosCol.document(folioId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Directory Users (Super Admin only; syncs allowedEmails automatically!) ---
    suspend fun saveDirectoryUser(
        existingId: String?,
        fullName: String,
        email: String,
        accessRole: AccessRole,
        department: String,
        active: Boolean
    ): Result<Unit> {
        var path = directoryUsersCol.path
        return try {
            val uid = requireUid()
            val cleanName = fullName.trim().take(100)
            val cleanEmail = email.trim().lowercase().take(120)
            val cleanDept = department.trim().take(60)
            require(cleanName.length >= 2 && emailRegex.matches(cleanEmail) && cleanDept.isNotEmpty()) {
                "Ingresa nombre completo, correo de Google válido y área."
            }
            val effectiveRole = if (cleanEmail == SUPER_ADMIN_EMAIL) AccessRole.SUPER_ADMIN else {
                if (accessRole == AccessRole.SUPER_ADMIN) AccessRole.ADMIN else accessRole
            }
            val ts = FieldValue.serverTimestamp()
            val targetId = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val docRef = directoryUsersCol.document(targetId)
            path = docRef.path

            val prevEmail: String? = if (existingId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "fullName" to cleanName,
                        "email" to cleanEmail,
                        "accessRole" to effectiveRole.name,
                        "department" to cleanDept,
                        "active" to if (cleanEmail == SUPER_ADMIN_EMAIL) true else active,
                        "createdBy" to uid,
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                ).await()
                null
            } else {
                val prev = docRef.get().await().getString("email")
                docRef.update(
                    mapOf(
                        "fullName" to cleanName,
                        "email" to cleanEmail,
                        "accessRole" to effectiveRole.name,
                        "department" to cleanDept,
                        "active" to if (cleanEmail == SUPER_ADMIN_EMAIL) true else active,
                        "updatedAt" to ts
                    )
                ).await()
                prev
            }

            syncAllowedEmail(
                emailRaw = cleanEmail,
                previousEmailRaw = prevEmail,
                fullName = cleanName,
                role = effectiveRole,
                active = active
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDirectoryUserActive(user: DirectoryUser, active: Boolean): Result<Unit> {
        val docRef = directoryUsersCol.document(user.id)
        return try {
            require(!user.isPrimaryAdmin) { "No se puede suspender al Súper Administrador." }
            docRef.update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
            val cleanEmail = normalizeEmail(user.email)
            if (cleanEmail != null && cleanEmail != SUPER_ADMIN_EMAIL) {
                val allowRef = allowedEmailsCol.document(cleanEmail)
                if (allowRef.get().await().exists()) {
                    allowRef.update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDirectoryUser(user: DirectoryUser): Result<Unit> {
        val docRef = directoryUsersCol.document(user.id)
        return try {
            require(!user.isPrimaryAdmin) { "No se puede eliminar al Súper Administrador." }
            docRef.delete().await()
            val cleanEmail = normalizeEmail(user.email)
            if (cleanEmail != null && cleanEmail != SUPER_ADMIN_EMAIL) {
                runCatching { allowedEmailsCol.document(cleanEmail).delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Initial Dataset Seed (Super Admin only; runs automatically on first empty launch) ---
    suspend fun seedInitialData(): Result<Unit> {
        return try {
            val uid = requireUid()
            val wsExists = workspaceRef.get().await().exists()
            val existingEmpIds = employeesCol.get().await().documents.mapTo(hashSetOf()) { it.id }
            val existingGoalIds = goalsCol.get().await().documents.mapTo(hashSetOf()) { it.id }
            val existingFolioIds = foliosCol.get().await().documents.mapTo(hashSetOf()) { it.id }
            val existingDirIds = directoryUsersCol.get().await().documents.mapTo(hashSetOf()) { it.id }

            val batch = db.batch()
            val ts = FieldValue.serverTimestamp()
            var writeCount = 0

            // Workspace meta (only create if missing; never overwrite immutable createdAt)
            if (!wsExists) {
                batch.set(
                    workspaceRef,
                    mapOf(
                        "companyName" to "Grupo Evasoft",
                        "superAdminEmail" to SUPER_ADMIN_EMAIL,
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                )
                writeCount++
            }

            // Sample employees
            val seedEmployees = listOf(
                Triple("EMP-001", "Carlos Méndez Ruiz", Pair("Coordinador Operativo", "Operaciones")),
                Triple("EMP-002", "Mariana Torres Vega", Pair("Contadora General", "Administración")),
                Triple("EMP-003", "Jorge Herrera Cruz", Pair("Especialista de Soporte", "Soporte TI")),
                Triple("EMP-004", "Sofía Navarro León", Pair("Ejecutiva de Compras", "Compras"))
            )
            seedEmployees.forEachIndexed { idx, (code, name, roleDept) ->
                val docId = "seed_emp_${idx + 1}"
                if (docId !in existingEmpIds) {
                    batch.set(
                        employeesCol.document(docId),
                        mapOf(
                            "code" to code,
                            "fullName" to name,
                            "roleTitle" to roleDept.first,
                            "department" to roleDept.second,
                            "phone" to "961${100 + idx}482${idx + 1}",
                            "active" to true,
                            "createdBy" to uid,
                            "createdAt" to ts,
                            "updatedAt" to ts
                        )
                    )
                    writeCount++
                }
            }

            // Sample goals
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
                val docId = "seed_goal_${idx + 1}"
                if (docId !in existingGoalIds) {
                    val st = if (current >= target) GoalStatus.COMPLETADA.name else GoalStatus.ACTIVA.name
                    batch.set(
                        goalsCol.document(docId),
                        mapOf(
                            "title" to title,
                            "department" to goalDepts[idx],
                            "targetValue" to target,
                            "currentValue" to current,
                            "unit" to "%",
                            "dueDate" to "2026-12-31",
                            "status" to st,
                            "notes" to goalNotes[idx],
                            "createdBy" to uid,
                            "createdAt" to ts,
                            "updatedAt" to ts
                        )
                    )
                    writeCount++
                }
            }

            // Sample folios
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
                val docId = "seed_folio_${idx + 1}"
                if (docId !in existingFolioIds) {
                    batch.set(
                        foliosCol.document(docId),
                        mapOf(
                            "folioNumber" to num,
                            "title" to title,
                            "category" to folioCats[idx],
                            "assignedTo" to folioAssignees[idx],
                            "amount" to amount,
                            "status" to folioStatuses[idx],
                            "notes" to "Registro inicial cargado automáticamente en la nube.",
                            "createdBy" to uid,
                            "createdAt" to ts,
                            "updatedAt" to ts
                        )
                    )
                    writeCount++
                }
            }

            // Register primary Super Admin in directoryUsers
            val superAdminDocId = "seed_super_admin"
            if (superAdminDocId !in existingDirIds) {
                batch.set(
                    directoryUsersCol.document(superAdminDocId),
                    mapOf(
                        "fullName" to "Emilio Dario Torres Angel",
                        "email" to SUPER_ADMIN_EMAIL,
                        "accessRole" to AccessRole.SUPER_ADMIN.name,
                        "department" to "Dirección General",
                        "active" to true,
                        "createdBy" to uid,
                        "createdAt" to ts,
                        "updatedAt" to ts
                    )
                )
                writeCount++
            }

            if (writeCount > 0) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, workspaceRef.path)
            Result.failure(e)
        }
    }
}
