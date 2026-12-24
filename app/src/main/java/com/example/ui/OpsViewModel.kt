package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessCheckState
import com.example.data.AccessLevel
import com.example.data.AttendanceRecord
import com.example.data.BusinessUnit
import com.example.data.CashPreliminaryCard
import com.example.data.CedisOrder
import com.example.data.DailyValuesCut
import com.example.data.DefaultOrgCatalog
import com.example.data.OpsRepository
import com.example.data.PeriodFinancialSummary
import com.example.data.ShiftChecklist
import com.example.data.StaffCredit
import com.example.data.SupervisionVisit
import com.example.data.UnitOperatingCost
import com.example.data.WorkTask
import com.example.data.friendlyFirestoreMessage
import com.example.util.OpsPdfExporter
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class OpsViewModel(
    private val opsRepository: OpsRepository,
    accessState: StateFlow<AccessCheckState>
) : ViewModel() {

    private fun <T> Flow<List<T>>.asSafeList(label: String): StateFlow<List<T>> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing $label", fsErr ?: error)
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val businessUnits: StateFlow<List<BusinessUnit>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) flowOf(DefaultOrgCatalog.defaultUnits)
            else opsRepository.observeBusinessUnits()
        }.asSafeList("businessUnits")

    val dailyCuts: StateFlow<List<DailyValuesCut>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            val s = state.session
            if (!s.accessLevel.canAccess(AccessLevel.JEFATURA)) return@flatMapLatest flowOf(emptyList())
            opsRepository.observeDailyCuts(s.accessLevel.canAccess(AccessLevel.GERENCIA), s.unitId)
        }.asSafeList("dailyCuts")

    val preliminaryCuts: StateFlow<List<CashPreliminaryCard>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            val s = state.session
            opsRepository.observePreliminaryCuts(s.accessLevel.canAccess(AccessLevel.GERENCIA), s.unitId)
        }.asSafeList("preliminaryCuts")

    val cedisOrders: StateFlow<List<CedisOrder>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            val s = state.session
            opsRepository.observeCedisOrders(s.accessLevel.canAccess(AccessLevel.GERENCIA), s.unitId)
        }.asSafeList("cedisOrders")

    val operatingCosts: StateFlow<List<UnitOperatingCost>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            if (!state.session.accessLevel.canAccess(AccessLevel.GERENCIA)) return@flatMapLatest flowOf(emptyList())
            opsRepository.observeOperatingCosts()
        }.asSafeList("operatingCosts")

    val shiftChecklists: StateFlow<List<ShiftChecklist>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            val s = state.session
            opsRepository.observeShiftChecklists(s.accessLevel.canAccess(AccessLevel.GERENCIA), s.unitId)
        }.asSafeList("shiftChecklists")

    val supervisionVisits: StateFlow<List<SupervisionVisit>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            if (!state.session.accessLevel.canAccess(AccessLevel.GERENCIA)) return@flatMapLatest flowOf(emptyList())
            opsRepository.observeSupervisionVisits()
        }.asSafeList("supervisionVisits")

    val attendanceRecords: StateFlow<List<AttendanceRecord>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            val s = state.session
            if (!s.accessLevel.canAccess(AccessLevel.JEFATURA)) return@flatMapLatest flowOf(emptyList())
            opsRepository.observeAttendanceRecords(s.accessLevel.canAccess(AccessLevel.GERENCIA), s.unitId)
        }.asSafeList("attendanceRecords")

    val staffCredits: StateFlow<List<StaffCredit>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            if (!state.session.accessLevel.canAccess(AccessLevel.GERENCIA)) return@flatMapLatest flowOf(emptyList())
            opsRepository.observeStaffCredits()
        }.asSafeList("staffCredits")

    val workTasks: StateFlow<List<WorkTask>> =
        accessState.flatMapLatest { state ->
            if (state !is AccessCheckState.Authorized) return@flatMapLatest flowOf(emptyList())
            val s = state.session
            opsRepository.observeWorkTasks(s.accessLevel.canAccess(AccessLevel.GERENCIA), s.unitId)
        }.asSafeList("workTasks")

    private val _busy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            accessState.collect { st ->
                if (st is AccessCheckState.Authorized && st.session.isSuperAdmin) {
                    opsRepository.autoSeedBusinessUnitsIfEmpty()
                }
            }
        }
    }

    private fun runOp(ok: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
                    .onSuccess { _messages.emit(ok) }
                    .onFailure { _messages.emit(friendlyFirestoreMessage(it)) }
            } finally {
                _busy.value = false
            }
        }
    }

    fun updateBusinessUnit(unit: BusinessUnit) =
        runOp("Unidad actualizada.") { opsRepository.updateBusinessUnit(unit) }

    fun saveDailyCut(cut: DailyValuesCut) =
        runOp("Corte de valores diarios guardado.") { opsRepository.saveDailyCut(cut) }

    fun savePreliminaryCut(card: CashPreliminaryCard) =
        runOp("Preliminar de caja guardado.") { opsRepository.savePreliminaryCut(card) }

    fun saveCedisOrder(order: CedisOrder) =
        runOp("Pedido a CEDIS guardado.") { opsRepository.saveCedisOrder(order) }

    fun saveOperatingCost(cost: UnitOperatingCost) =
        runOp("Costos reales guardados.") { opsRepository.saveOperatingCost(cost) }

    fun saveShiftChecklist(checklist: ShiftChecklist) =
        runOp("Checklist guardado.") { opsRepository.saveShiftChecklist(checklist) }

    fun saveSupervisionVisit(visit: SupervisionVisit) =
        runOp("Visita de supervisión guardada.") { opsRepository.saveSupervisionVisit(visit) }

    fun saveAttendance(record: AttendanceRecord) =
        runOp("Asistencia registrada.") { opsRepository.saveAttendance(record) }

    fun saveStaffCredit(credit: StaffCredit) =
        runOp("Movimiento de crédito/consumo guardado.") { opsRepository.saveStaffCredit(credit) }

    fun saveWorkTask(task: WorkTask) =
        runOp("Tarea guardada.") { opsRepository.saveWorkTask(task) }

    fun deleteWorkTask(taskId: String) =
        runOp("Tarea eliminada.") { opsRepository.deleteWorkTask(taskId) }

    fun exportDailyCutPdf(context: Context, cut: DailyValuesCut, unitName: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                OpsPdfExporter.exportDailyValuesCutPdf(context, cut, unitName)
                    .onSuccess {
                        _messages.emit("PDF guardado en ${it.displayPath}")
                        ReportExporter.launchShareIntent(context, it)
                    }
                    .onFailure { _messages.emit("Error al exportar PDF: ${it.localizedMessage}") }
            } finally { _busy.value = false }
        }
    }

    fun exportPreliminaryPdf(context: Context, card: CashPreliminaryCard, unitName: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                OpsPdfExporter.exportPreliminaryCutPdf(context, card, unitName)
                    .onSuccess {
                        _messages.emit("PDF guardado en ${it.displayPath}")
                        ReportExporter.launchShareIntent(context, it)
                    }
                    .onFailure { _messages.emit("Error al exportar PDF: ${it.localizedMessage}") }
            } finally { _busy.value = false }
        }
    }

    fun exportCedisPdf(context: Context, order: CedisOrder, unitName: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                OpsPdfExporter.exportCedisOrderPdf(context, order, unitName)
                    .onSuccess {
                        _messages.emit("PDF guardado en ${it.displayPath}")
                        ReportExporter.launchShareIntent(context, it)
                    }
                    .onFailure { _messages.emit("Error al exportar PDF: ${it.localizedMessage}") }
            } finally { _busy.value = false }
        }
    }

    fun exportIncomeStatementPdf(context: Context, summary: PeriodFinancialSummary) {
        viewModelScope.launch {
            _busy.value = true
            try {
                OpsPdfExporter.exportIncomeStatementPdf(context, summary)
                    .onSuccess {
                        _messages.emit("PDF guardado en ${it.displayPath}")
                        ReportExporter.launchShareIntent(context, it)
                    }
                    .onFailure { _messages.emit("Error al exportar PDF: ${it.localizedMessage}") }
            } finally { _busy.value = false }
        }
    }

    fun exportShiftChecklistPdf(context: Context, checklist: com.example.data.ShiftChecklist, unitName: String) {
        viewModelScope.launch {
            _busy.value = true
            try {
                OpsPdfExporter.exportShiftChecklistPdf(context, checklist, unitName)
                    .onSuccess {
                        _messages.emit("PDF guardado en ${it.displayPath}")
                        ReportExporter.launchShareIntent(context, it)
                    }
                    .onFailure { _messages.emit("Error al exportar PDF: ${it.localizedMessage}") }
            } finally { _busy.value = false }
        }
    }

    fun submitForApproval(
        collectionName: String,
        docId: String,
        actorName: String,
        label: String = "Documento"
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                opsRepository.updateDocumentApproval(
                    collectionName = collectionName,
                    docId = docId,
                    status = com.example.data.ApprovalStatus.ENVIADO,
                    actorName = actorName,
                    note = null
                ).onSuccess {
                    _messages.emit("$label enviado a Dirección / Gerencia Administrativa.")
                }.onFailure {
                    _messages.emit("No se pudo enviar: ${it.localizedMessage}")
                }
            } finally { _busy.value = false }
        }
    }

    fun decideApproval(
        collectionName: String,
        docId: String,
        approved: Boolean,
        actorName: String,
        note: String?
    ) {
        viewModelScope.launch {
            _busy.value = true
            try {
                val targetStatus = if (approved) com.example.data.ApprovalStatus.APROBADO
                else com.example.data.ApprovalStatus.RECHAZADO
                opsRepository.updateDocumentApproval(
                    collectionName = collectionName,
                    docId = docId,
                    status = targetStatus,
                    actorName = actorName,
                    note = note
                ).onSuccess {
                    _messages.emit(if (approved) "Documento aprobado." else "Documento rechazado con observación.")
                }.onFailure {
                    _messages.emit("No se pudo actualizar: ${it.localizedMessage}")
                }
            } finally { _busy.value = false }
        }
    }

    private companion object {
        const val TAG = "OpsVM"
    }
}
