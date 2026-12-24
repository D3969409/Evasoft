package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessCheckState
import com.example.data.AccessRole
import com.example.data.DirectoryUser
import com.example.data.Employee
import com.example.data.EvasoftRepository
import com.example.data.Folio
import com.example.data.FolioStatus
import com.example.data.FormRecord
import com.example.data.FormStatus
import com.example.data.FormTemplateType
import com.example.data.Goal
import com.example.data.GoalStatus
import com.example.data.LearningCategory
import com.example.data.LearningLevel
import com.example.data.LearningModule
import com.example.data.LearningProgress
import com.example.data.AccessLevel
import com.example.data.DefaultOrgCatalog
import com.example.data.JobPosition
import com.example.data.UiState
import com.example.data.WorkplaceRepository
import com.example.data.friendlyFirestoreMessage
import com.example.util.ExportResult
import com.example.util.ReportExporter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class EvasoftViewModel(
    private val repository: EvasoftRepository,
    private val workplaceRepository: WorkplaceRepository
) : ViewModel() {

    private val _accessState = MutableStateFlow<AccessCheckState>(AccessCheckState.Checking)
    val accessState: StateFlow<AccessCheckState> = _accessState.asStateFlow()

    private fun <T> Flow<T>.asGatedUiStateFlow(label: String): StateFlow<UiState<T>> =
        _accessState
            .flatMapLatest { state ->
                if (state !is AccessCheckState.Authorized) {
                    flowOf<UiState<T>>(UiState.Loading)
                } else {
                    this.map<T, UiState<T>> { UiState.Success(it) }
                        .catch { error ->
                            val fsErr = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsErr == null && error is CancellationException) throw error
                            val rootError = fsErr ?: error
                            Log.w(TAG, "Error observing $label", rootError)
                            emit(UiState.Error(friendlyFirestoreMessage(rootError)))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val employees: StateFlow<UiState<List<Employee>>> =
        repository.observeEmployees().asGatedUiStateFlow("employees")

    val goals: StateFlow<UiState<List<Goal>>> =
        repository.observeGoals().asGatedUiStateFlow("goals")

    val folios: StateFlow<UiState<List<Folio>>> =
        repository.observeFolios().asGatedUiStateFlow("folios")

    val directoryUsers: StateFlow<UiState<List<DirectoryUser>>> =
        repository.observeDirectoryUsers().asGatedUiStateFlow("directoryUsers")

    val formRecords: StateFlow<UiState<List<FormRecord>>> =
        workplaceRepository.observeFormRecords().asGatedUiStateFlow("formRecords")

    val learningModules: StateFlow<UiState<List<LearningModule>>> =
        workplaceRepository.observeLearningModules().asGatedUiStateFlow("learningModules")

    val learningProgress: StateFlow<UiState<List<LearningProgress>>> =
        _accessState
            .flatMapLatest { state ->
                if (state !is AccessCheckState.Authorized) {
                    flowOf<UiState<List<LearningProgress>>>(UiState.Loading)
                } else {
                    workplaceRepository.observeLearningProgress(
                        isSuperAdmin = state.session.isSuperAdmin,
                        uid = state.session.uid
                    )
                        .map<List<LearningProgress>, UiState<List<LearningProgress>>> { UiState.Success(it) }
                        .catch { error ->
                            val fsErr = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (fsErr == null && error is CancellationException) throw error
                            val rootError = fsErr ?: error
                            Log.w(TAG, "Error observing learningProgress", rootError)
                            emit(UiState.Error(friendlyFirestoreMessage(rootError)))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastExport = MutableStateFlow<ExportResult?>(null)
    val lastExport: StateFlow<ExportResult?> = _lastExport.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        verifyAccessAndSeed()
    }

    fun verifyAccessAndSeed() {
        viewModelScope.launch {
            _accessState.value = AccessCheckState.Checking
            val result = repository.verifyCurrentUserAccess()
            _accessState.value = result
            if (result is AccessCheckState.Authorized && result.session.isSuperAdmin) {
                repository.autoSeedIfEmpty()
                    .onFailure { Log.w(TAG, "Auto-seed core failed: ${it.message}") }
                workplaceRepository.autoSeedWorkplaceIfEmpty()
                    .onFailure { Log.w(TAG, "Auto-seed workplace failed: ${it.message}") }
            }
        }
    }

    private fun currentSessionIsSuperAdmin(): Boolean =
        (_accessState.value as? AccessCheckState.Authorized)?.session?.isSuperAdmin == true

    private fun requireSuperAdmin(): Boolean {
        val allowed = currentSessionIsSuperAdmin()
        if (!allowed) {
            _messages.tryEmit("Solo el Súper Administrador puede realizar esta acción.")
        }
        return allowed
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

    // --- Employees ---
    fun saveEmployee(
        existingId: String?,
        code: String,
        fullName: String,
        roleTitle: String,
        department: String,
        email: String?,
        phone: String?,
        active: Boolean,
        jobPosition: JobPosition = JobPosition.COCINERO,
        unitId: String = "dk_box"
    ) {
        if (!requireSuperAdmin()) return
        val msg = if (existingId.isNullOrBlank()) {
            if (!email.isNullOrBlank()) "Empleado guardado y correo autorizado." else "Empleado registrado en la nube."
        } else {
            "Empleado actualizado."
        }
        runMutation(msg) {
            repository.saveEmployee(existingId, code, fullName, roleTitle, department, email, phone, active, jobPosition, unitId)
        }
    }

    fun toggleEmployeeActive(employee: Employee) {
        if (!requireSuperAdmin()) return
        val newActive = !employee.active
        runMutation(if (newActive) "Empleado reactivado." else "Empleado suspendido (acceso revocado).") {
            repository.toggleEmployeeActive(employee, newActive)
        }
    }

    fun deleteEmployee(employee: Employee) {
        if (!requireSuperAdmin()) return
        runMutation("Empleado eliminado y acceso revocado.") {
            repository.deleteEmployee(employee)
        }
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
        val msg = if (existingId.isNullOrBlank()) "Meta registrada en la nube." else "Meta actualizada."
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
        if (!requireSuperAdmin()) return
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
        if (!requireSuperAdmin()) return
        runMutation("Folio eliminado.") { repository.deleteFolio(folioId) }
    }

    // --- Directory Users ---
    fun saveDirectoryUser(
        existingId: String?,
        fullName: String,
        email: String,
        accessRole: AccessRole,
        department: String,
        active: Boolean,
        jobPosition: JobPosition = JobPosition.fromRole(accessRole),
        unitId: String = DefaultOrgCatalog.ALL_UNITS_ID
    ) {
        if (!requireSuperAdmin()) return
        val msg = if (existingId.isNullOrBlank()) "Correo autorizado agregado." else "Usuario actualizado."
        runMutation(msg) {
            repository.saveDirectoryUser(existingId, fullName, email, accessRole, department, active, jobPosition, unitId)
        }
    }

    fun toggleDirectoryUserActive(user: DirectoryUser) {
        if (!requireSuperAdmin()) return
        val newActive = !user.active
        runMutation(if (newActive) "Acceso activado." else "Acceso revocado.") {
            repository.toggleDirectoryUserActive(user, newActive)
        }
    }

    fun deleteDirectoryUser(user: DirectoryUser) {
        if (!requireSuperAdmin()) return
        runMutation("Usuario eliminado y acceso revocado.") {
            repository.deleteDirectoryUser(user)
        }
    }

    // --- Workplace Form Records ---
    fun saveFormRecord(
        existingId: String?,
        templateType: FormTemplateType,
        existingFolioCode: String?,
        title: String,
        department: String,
        preparedBy: String,
        recordDate: String,
        status: FormStatus,
        fields: Map<String, String>,
        checklistStates: Map<String, Boolean>,
        observations: String?,
        signatureConfirmed: Boolean
    ) {
        val msg = if (existingId.isNullOrBlank()) "Formato guardado en la nube." else "Formato actualizado."
        runMutation(msg) {
            workplaceRepository.saveFormRecord(
                existingId, templateType, existingFolioCode, title, department,
                preparedBy, recordDate, status, fields, checklistStates, observations, signatureConfirmed
            )
        }
    }

    fun updateFormStatus(formId: String, status: FormStatus) {
        runMutation("Formato marcado como ${status.label}.") {
            workplaceRepository.updateFormStatus(formId, status)
        }
    }

    fun deleteFormRecord(formId: String) {
        if (!requireSuperAdmin()) return
        runMutation("Formato eliminado.") { workplaceRepository.deleteFormRecord(formId) }
    }

    fun exportFormPdf(context: Context, record: FormRecord, shareAfter: Boolean = true) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                ReportExporter.exportFormPdf(context, record)
                    .onSuccess { result ->
                        _lastExport.value = result
                        _messages.emit("PDF guardado en ${result.displayPath}")
                        if (shareAfter) {
                            ReportExporter.launchShareIntent(context, result)
                        }
                    }
                    .onFailure {
                        _messages.emit("No se pudo generar PDF: ${it.localizedMessage ?: "Error"}")
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- Learning Modules & Progress ---
    fun saveLearningModule(
        existingId: String?,
        title: String,
        category: LearningCategory,
        level: LearningLevel,
        durationMinutes: Int,
        summary: String,
        steps: List<String>,
        keyPoints: List<String>,
        quizQuestion: String,
        quizOptions: List<String>,
        quizCorrectIndex: Int
    ) {
        val levelAllowed = (_accessState.value as? AccessCheckState.Authorized)?.session?.accessLevel?.canAccess(AccessLevel.GERENCIA) == true
        if (!levelAllowed) {
            _messages.tryEmit("Solo Dirección o Gerencia puede publicar cursos y recetarios.")
            return
        }
        val msg = if (existingId.isNullOrBlank()) "Módulo de aprendizaje publicado." else "Módulo actualizado."
        runMutation(msg) {
            workplaceRepository.saveLearningModule(
                existingId, title, category, level, durationMinutes, summary,
                steps, keyPoints, quizQuestion, quizOptions, quizCorrectIndex
            )
        }
    }

    fun deleteLearningModule(moduleId: String) {
        if (!requireSuperAdmin()) return
        runMutation("Módulo eliminado.") { workplaceRepository.deleteLearningModule(moduleId) }
    }

    fun recordModuleProgress(moduleId: String, completed: Boolean, quizScore: Int) {
        val msg = if (completed) "¡Módulo completado y guardado en tu perfil!" else "Avance guardado."
        runMutation(msg) {
            workplaceRepository.saveLearningProgress(moduleId, completed, quizScore)
        }
    }

    // --- Cloud Seed & Reports ---
    fun seedInitialData() {
        if (!requireSuperAdmin()) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val core = repository.seedInitialData()
                val wp = workplaceRepository.seedWorkplaceContent()
                if (core.isSuccess && wp.isSuccess) {
                    _messages.emit("Datos iniciales, formatos y capacitación cargados en Firestore.")
                } else {
                    val err = core.exceptionOrNull() ?: wp.exceptionOrNull()
                    _messages.emit(friendlyFirestoreMessage(err ?: IllegalStateException("Error al cargar datos")))
                }
            } finally {
                _isBusy.value = false
            }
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
