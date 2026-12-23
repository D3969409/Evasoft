package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessRole
import com.example.data.ActiveStaffSession
import com.example.data.DirectoryUser
import com.example.data.Employee
import com.example.data.EvasoftRepository
import com.example.data.Folio
import com.example.data.FolioStatus
import com.example.data.Goal
import com.example.data.GoalStatus
import com.example.data.UiState
import com.example.data.WorkspaceProfile
import com.example.data.friendlyFirestoreMessage
import com.example.util.ExportResult
import com.example.util.ReportExporter
import com.example.util.SecurityUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EvasoftViewModel(
    private val repository: EvasoftRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String
) : ViewModel() {

    private fun <T> Flow<T>.asUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val workspaceProfile: StateFlow<UiState<WorkspaceProfile?>> =
        repository.observeWorkspaceProfile().asUiStateFlow("workspaceProfile")

    val employees: StateFlow<UiState<List<Employee>>> =
        repository.observeEmployees().asUiStateFlow("employees")

    val goals: StateFlow<UiState<List<Goal>>> =
        repository.observeGoals().asUiStateFlow("goals")

    val folios: StateFlow<UiState<List<Folio>>> =
        repository.observeFolios().asUiStateFlow("folios")

    val directoryUsers: StateFlow<UiState<List<DirectoryUser>>> =
        repository.observeDirectoryUsers().asUiStateFlow("directoryUsers")

    private val _activeStaffSession = MutableStateFlow<ActiveStaffSession?>(null)
    val activeStaffSession: StateFlow<ActiveStaffSession?> = _activeStaffSession.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastExport = MutableStateFlow<ExportResult?>(null)
    val lastExport: StateFlow<ExportResult?> = _lastExport.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureWorkspaceProfile(userDisplayName, userEmail)
                .onFailure { Log.w(TAG, "Failed to ensure workspace profile: ${it.message}") }
        }
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                block()
                    .onSuccess { _messages.emit(successMessage) }
                    .onFailure { _messages.emit(friendlyFirestoreMessage(it)) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun requireSuperAdmin(): Boolean {
        val allowed = _activeStaffSession.value?.isSuperAdmin == true
        if (!allowed) {
            _messages.tryEmit("Solo el Súper Administrador puede realizar esta acción.")
        }
        return allowed
    }

    // --- Private Super Admin & Staff Authentication ---
    fun setupSuperAdmin(
        adminName: String,
        adminEmail: String,
        rawPassword: String
    ) {
        val cleanName = adminName.trim()
        val cleanEmail = adminEmail.trim().lowercase()
        if (cleanName.length < 2) {
            _messages.tryEmit("Ingresa el nombre del Súper Administrador.")
            return
        }
        if (cleanEmail.length < 3) {
            _messages.tryEmit("Ingresa un correo o usuario válido.")
            return
        }
        if (rawPassword.length < 8) {
            _messages.tryEmit("La contraseña debe tener al menos 8 caracteres.")
            return
        }

        val salt = SecurityUtils.generateSaltHex()
        val hash = SecurityUtils.hashPassword(rawPassword, salt)

        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.configureSuperAdmin(cleanName, cleanEmail, hash, salt)
                    .onSuccess {
                        _activeStaffSession.value = ActiveStaffSession(
                            displayName = cleanName,
                            email = cleanEmail,
                            role = AccessRole.SUPER_ADMIN,
                            department = "Dirección General",
                            isSuperAdmin = true
                        )
                        _messages.emit("Súper Administrador configurado y cifrado en la nube.")
                    }
                    .onFailure { _messages.emit(friendlyFirestoreMessage(it)) }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateSuperAdminPassword(newPassword: String) {
        if (!requireSuperAdmin()) return
        val profile = (workspaceProfile.value as? UiState.Success)?.data ?: run {
            _messages.tryEmit("No se encontró el perfil del espacio.")
            return
        }
        val name = profile.superAdminName?.ifBlank { userDisplayName } ?: userDisplayName
        val email = profile.superAdminEmail?.ifBlank { userEmail } ?: userEmail
        setupSuperAdmin(name, email, newPassword)
    }

    fun loginStaff(identifier: String, rawPassword: String): String? {
        val cleanId = identifier.trim().lowercase()
        if (cleanId.isEmpty() || rawPassword.isEmpty()) {
            return "Ingresa tu usuario/correo y contraseña."
        }

        val profile = (workspaceProfile.value as? UiState.Success)?.data
        val adminEmail = profile?.superAdminEmail?.trim()?.lowercase()
        val adminName = profile?.superAdminName?.trim()?.lowercase()

        // 1. Check Super Admin credentials first
        if (profile != null &&
            !profile.superAdminPasswordHash.isNullOrBlank() &&
            !profile.superAdminPasswordSalt.isNullOrBlank()
        ) {
            val idMatches = cleanId == adminEmail || cleanId == adminName
            if (idMatches && SecurityUtils.verifyPassword(
                    rawPassword,
                    profile.superAdminPasswordSalt,
                    profile.superAdminPasswordHash
                )
            ) {
                _activeStaffSession.value = ActiveStaffSession(
                    displayName = profile.superAdminName ?: userDisplayName,
                    email = profile.superAdminEmail ?: userEmail,
                    role = AccessRole.SUPER_ADMIN,
                    department = "Dirección General",
                    isSuperAdmin = true
                )
                return null
            }
        }

        // 2. Check authorized staff created by the Super Admin
        val staffList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
        val match = staffList.firstOrNull { user ->
            user.active &&
                user.hasCredentials &&
                (user.email.trim().lowercase() == cleanId ||
                    (user.username?.trim()?.lowercase() == cleanId && cleanId.isNotEmpty()))
        }

        if (match != null && SecurityUtils.verifyPassword(
                rawPassword,
                match.passwordSalt,
                match.passwordHash
            )
        ) {
            val isRoleSuperAdmin = match.parsedRole == AccessRole.SUPER_ADMIN
            _activeStaffSession.value = ActiveStaffSession(
                displayName = match.fullName,
                email = match.email,
                role = match.parsedRole,
                department = match.department,
                isSuperAdmin = isRoleSuperAdmin
            )
            return null
        }

        return "Credenciales inválidas o usuario inactivo. Solo el Súper Administrador puede autorizar cuentas."
    }

    fun switchStaffUser() {
        _activeStaffSession.value = null
    }

    // --- Employees ---
    fun saveEmployee(
        existingId: String?,
        code: String,
        fullName: String,
        roleTitle: String,
        department: String,
        email: String?,
        phone: String?,
        active: Boolean
    ) {
        val msg = if (existingId.isNullOrBlank()) "Empleado registrado en la nube." else "Empleado actualizado."
        runMutation(msg) {
            repository.saveEmployee(existingId, code, fullName, roleTitle, department, email, phone, active)
        }
    }

    fun toggleEmployeeActive(employee: Employee) {
        val newActive = !employee.active
        runMutation(if (newActive) "Empleado reactivado." else "Empleado marcado como inactivo.") {
            repository.toggleEmployeeActive(employee.id, newActive)
        }
    }

    fun deleteEmployee(employeeId: String) {
        runMutation("Empleado eliminado.") { repository.deleteEmployee(employeeId) }
    }

    // --- Goals ---
    fun saveGoal(
        existingId: String?,
        title: String,
        department: String,
        targetValue: Double,
        currentValue: Double,
        unit: String,
        dueDate: String?,
        status: GoalStatus,
        notes: String?
    ) {
        val msg = if (existingId.isNullOrBlank()) "Meta registrada." else "Meta actualizada."
        runMutation(msg) {
            repository.saveGoal(existingId, title, department, targetValue, currentValue, unit, dueDate, status, notes)
        }
    }

    fun incrementGoal(goal: Goal, stepPercent: Double = 0.1) {
        val increment = (goal.targetValue * stepPercent).coerceAtLeast(1.0)
        val nextValue = (goal.currentValue + increment).coerceAtMost(goal.targetValue)
        val nextStatus = if (nextValue >= goal.targetValue) GoalStatus.COMPLETADA else GoalStatus.ACTIVA
        runMutation("Avance actualizado.") {
            repository.updateGoalProgress(goal.id, nextValue, nextStatus)
        }
    }

    fun markGoalCompleted(goal: Goal) {
        runMutation("¡Meta completada!") {
            repository.updateGoalProgress(goal.id, goal.targetValue, GoalStatus.COMPLETADA)
        }
    }

    fun deleteGoal(goalId: String) {
        runMutation("Meta eliminada.") { repository.deleteGoal(goalId) }
    }

    // --- Folios ---
    fun saveFolio(
        existingId: String?,
        folioNumber: String?,
        title: String,
        category: String,
        assignedTo: String?,
        amount: Double,
        status: FolioStatus,
        notes: String?,
        photoBase64: String?
    ) {
        val msg = if (existingId.isNullOrBlank()) "Folio creado y sincronizado." else "Folio actualizado."
        runMutation(msg) {
            repository.saveFolio(existingId, folioNumber, title, category, assignedTo, amount, status, notes, photoBase64)
        }
    }

    fun updateFolioStatus(folioId: String, status: FolioStatus) {
        runMutation("Estado cambiado a ${status.label}.") {
            repository.updateFolioStatus(folioId, status)
        }
    }

    fun deleteFolio(folioId: String) {
        runMutation("Folio eliminado.") { repository.deleteFolio(folioId) }
    }

    // --- Directory Users (Super Admin ONLY) ---
    fun saveDirectoryUser(
        existingId: String?,
        fullName: String,
        username: String?,
        email: String,
        accessRole: AccessRole,
        department: String,
        active: Boolean,
        rawPassword: String?
    ) {
        if (!requireSuperAdmin()) return

        var passwordHash: String? = null
        var passwordSalt: String? = null
        val cleanPw = rawPassword?.trim().orEmpty()
        if (existingId.isNullOrBlank() && cleanPw.length < 6) {
            _messages.tryEmit("Asigna una contraseña inicial de al menos 6 caracteres.")
            return
        }
        if (cleanPw.isNotEmpty()) {
            if (cleanPw.length < 6) {
                _messages.tryEmit("La contraseña debe tener al menos 6 caracteres.")
                return
            }
            passwordSalt = SecurityUtils.generateSaltHex()
            passwordHash = SecurityUtils.hashPassword(cleanPw, passwordSalt)
        }

        val msg = if (existingId.isNullOrBlank()) "Usuario autorizado creado por Súper Admin." else "Usuario actualizado."
        runMutation(msg) {
            repository.saveDirectoryUser(
                existingId = existingId,
                fullName = fullName,
                username = username,
                email = email,
                accessRole = accessRole,
                department = department,
                active = active,
                passwordHash = passwordHash,
                passwordSalt = passwordSalt
            )
        }
    }

    fun toggleDirectoryUserActive(user: DirectoryUser) {
        if (!requireSuperAdmin()) return
        val newActive = !user.active
        runMutation(if (newActive) "Acceso activado." else "Acceso desactivado.") {
            repository.toggleDirectoryUserActive(user.id, newActive)
        }
    }

    fun deleteDirectoryUser(docId: String) {
        if (!requireSuperAdmin()) return
        runMutation("Usuario eliminado.") { repository.deleteDirectoryUser(docId) }
    }

    // --- Cloud Seed & Reports ---
    fun seedInitialData() {
        if (!requireSuperAdmin()) return
        runMutation("Datos iniciales sincronizados en Firestore.") {
            val adminName = _activeStaffSession.value?.displayName ?: userDisplayName
            val adminEmail = _activeStaffSession.value?.email ?: userEmail
            repository.seedInitialData(adminName, adminEmail)
        }
    }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val empList = (employees.value as? UiState.Success)?.data.orEmpty()
                val goalList = (goals.value as? UiState.Success)?.data.orEmpty()
                val folioList = (folios.value as? UiState.Success)?.data.orEmpty()
                val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
                ReportExporter.exportCsv(context, empList, goalList, folioList, dirList)
                    .onSuccess { result ->
                        _lastExport.value = result
                        _messages.emit("CSV guardado en ${result.displayPath}")
                    }
                    .onFailure {
                        _messages.emit("No se pudo exportar CSV: ${it.localizedMessage ?: "Error"}")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportPdf(context: Context) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val empList = (employees.value as? UiState.Success)?.data.orEmpty()
                val goalList = (goals.value as? UiState.Success)?.data.orEmpty()
                val folioList = (folios.value as? UiState.Success)?.data.orEmpty()
                val dirList = (directoryUsers.value as? UiState.Success)?.data.orEmpty()
                ReportExporter.exportPdf(context, empList, goalList, folioList, dirList)
                    .onSuccess { result ->
                        _lastExport.value = result
                        _messages.emit("PDF guardado en ${result.displayPath}")
                    }
                    .onFailure {
                        _messages.emit("No se pudo exportar PDF: ${it.localizedMessage ?: "Error"}")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private companion object {
        const val TAG = "EvasoftVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
