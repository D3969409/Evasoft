package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ReportPeriod(val label: String) {
    DIARIO("Diario"),
    SEMANAL("Semanal"),
    MENSUAL("Mensual")
}

enum class ApprovalStatus(val label: String) {
    BORRADOR("Borrador"),
    ENVIADO("Por aprobar"),
    APROBADO("Aprobado"),
    RECHAZADO("Rechazado");

    companion object {
        fun fromRaw(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: BORRADOR
    }
}

// --- 1. Corte de Valores Diarios (Gerencia / Jefatura / Dirección) ---
@Keep
@IgnoreExtraProperties
data class DailyValuesCut(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val folioCode: String = "",
    val date: String = "", // yyyy-MM-dd
    val shift: String = "Completo",
    // Per-store map: "Box Burguer" -> { "UBER": 1200.0, "DIDI_VOUCHER": 800.0, "RAPPI": 600.0, "DIDI_EFECTIVO": 400.0, "VENTA_FISICA": 900.0 }
    val storeSales: Map<String, Map<String, Double>> = emptyMap(),
    val cashPhysicalReceived: Double = 0.0,
    val bankTransferReceived: Double = 0.0,
    val terminalCardReceived: Double = 0.0,
    // Supplier expenses: "Sam's Club" -> { "concept": "...", "amount": 500.0, "hasTicket": true }
    val supplierExpenses: Map<String, Map<String, Any>> = emptyMap(),
    val appRatingAvg: Double = 0.0,
    val complaintsCount: Int = 0,
    val deliveredBy: String = "",
    val receivedBy: String = "Emilio Darío Torres Angel",
    val notes: String? = null,
    val approvalStatus: String = ApprovalStatus.BORRADOR.name,
    val submittedBy: String? = null,
    val approvedBy: String? = null,
    val approvalNote: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedApprovalStatus: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
    fun channelTotal(channel: SalesChannel): Double =
        storeSales.values.sumOf { (it[channel.name] ?: 0.0) }

    val digitalVoucherTotal: Double
        get() = channelTotal(SalesChannel.UBER) +
            channelTotal(SalesChannel.DIDI_VOUCHER) +
            channelTotal(SalesChannel.RAPPI)

    val didiCashTotal: Double get() = channelTotal(SalesChannel.DIDI_EFECTIVO)
    val physicalSaleTotal: Double get() = channelTotal(SalesChannel.VENTA_FISICA)
    val grossSalesTotal: Double get() = digitalVoucherTotal + didiCashTotal + physicalSaleTotal
    val digitalTaxableSales: Double get() = digitalVoucherTotal + didiCashTotal
    val cashReceivedTotal: Double get() = didiCashTotal + physicalSaleTotal
    val valuesReceivedInBranch: Double
        get() = cashPhysicalReceived + bankTransferReceived + terminalCardReceived

    val expensesTotal: Double
        get() = supplierExpenses.values.sumOf { (it["amount"] as? Number)?.toDouble() ?: 0.0 }
}

// --- 2. Tarjeta de Corte de Caja (Preliminar de Caja — Todos los puestos) ---
@Keep
@IgnoreExtraProperties
data class CashPreliminaryCard(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val folioCode: String = "",
    val date: String = "",
    val shift: String = "Matutino",
    val openingCash: Double = 0.0,
    // Store -> Channel -> Last order number text
    val lastOrderNumbers: Map<String, Map<String, String>> = emptyMap(),
    val closingCashDelivered: Double = 0.0,
    val withdrawalsNotes: String? = null,
    val deliveredBy: String = "",
    val receivedBy: String = "",
    val approvalStatus: String = ApprovalStatus.BORRADOR.name,
    val submittedBy: String? = null,
    val approvedBy: String? = null,
    val approvalNote: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedApprovalStatus: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
}

// --- 3. Pedido a CEDIS por Proveedor y Registro de Mermas ---
enum class CedisOrderStatus(val label: String) {
    SOLICITADO("Solicitado"),
    AUTORIZADO("Autorizado"),
    ENTREGADO("Entregado");

    companion object {
        fun fromRaw(raw: String?): CedisOrderStatus =
            entries.firstOrNull { it.name == raw } ?: SOLICITADO
    }
}

@Keep
@IgnoreExtraProperties
data class CedisOrder(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val folioCode: String = "",
    val requestDate: String = "",
    val deliveryDate: String = "",
    val status: String = CedisOrderStatus.SOLICITADO.name,
    // Key: "SAMS::Chapata" -> map { "existencia": 2.0, "pedido": 5.0, "merma": 0.0 }
    val items: Map<String, Map<String, Double>> = emptyMap(),
    // Extraordinary items: list of maps { "description": "...", "existencia": "1", "pedido": "3", "merma": "0" }
    val extraordinaryItems: List<Map<String, String>> = emptyList(),
    val estimatedTotalCost: Double = 0.0,
    val observations: String? = null,
    val requestedBy: String = "",
    val reviewedBy: String = "Karla Stefhanie Trujillo Ovilla",
    val authorizedBy: String = "Emilio Darío Torres Angel",
    val approvalStatus: String = ApprovalStatus.BORRADOR.name,
    val submittedBy: String? = null,
    val approvedBy: String? = null,
    val approvalNote: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: CedisOrderStatus get() = CedisOrderStatus.fromRaw(status)
    val parsedApprovalStatus: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)

    val requestedItemCount: Int
        get() = items.values.count { (it["pedido"] ?: 0.0) > 0.0 } +
            extraordinaryItems.count { (it["pedido"]?.toDoubleOrNull() ?: 0.0) > 0.0 }

    val totalMermasCount: Double
        get() = items.values.sumOf { it["merma"] ?: 0.0 }
}

// --- 4. Real Operating Costs (Dirección only — for P&L / Estado de Resultados) ---
@Keep
@IgnoreExtraProperties
data class UnitOperatingCost(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val date: String = "", // yyyy-MM-dd
    val servicesCost: Double = 0.0,
    val rentCost: Double = 0.0,
    val indirectCost: Double = 0.0,
    val payrollCost: Double = 0.0,
    val staffFoodCost: Double = 0.0,
    val notes: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val total: Double get() = servicesCost + rentCost + indirectCost + payrollCost + staffFoodCost
}

// --- 5. Shift Checklists (Apertura, Intermedio, Cierre) ---
enum class ShiftChecklistType(val label: String) {
    APERTURA("Apertura"),
    INTERMEDIO("Intermedio"),
    CIERRE("Cierre");

    val template: ChecklistTemplateDef
        get() = ChecklistTemplates.templateFor(this)

    val defaultItems: List<String>
        get() = template.allItems.map { it.text }

    val totalCount: Int
        get() = template.totalCount

    companion object {
        fun fromRaw(raw: String?): ShiftChecklistType =
            entries.firstOrNull { it.name == raw } ?: APERTURA
    }
}

@Keep
@IgnoreExtraProperties
data class ShiftChecklist(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val type: String = ShiftChecklistType.APERTURA.name,
    val date: String = "",
    val dayLabel: String? = null,
    val checkedItems: Map<String, Boolean> = emptyMap(),
    // Compressed JPEG base64 photos keyed by section timeBadge or item id (capped at 10)
    val evidencePhotos: Map<String, String> = emptyMap(),
    val notes: String? = null,
    val completedBy: String = "",
    val reviewedBy: String? = null,
    val approvalStatus: String = ApprovalStatus.BORRADOR.name,
    val submittedBy: String? = null,
    val approvedBy: String? = null,
    val approvalNote: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ShiftChecklistType get() = ShiftChecklistType.fromRaw(type)
    val parsedApprovalStatus: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
    val doneCount: Int
        get() {
            val tmpl = parsedType.template
            val matched = tmpl.allItems.count { isItemChecked(it) }
            // Fall back to raw true count if legacy checklist used older text keys
            return if (matched > 0) matched else checkedItems.values.count { it }
        }

    fun isItemChecked(item: ChecklistItemDef): Boolean =
        checkedItems[item.id] == true || checkedItems[item.text] == true
}

// --- 6. Visitas de Supervisión (Gerencia & Dirección) ---
@Keep
@IgnoreExtraProperties
data class SupervisionVisit(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val date: String = "",
    val supervisorName: String = "",
    val equipmentList: List<String> = DefaultOrgCatalog.defaultIndustrialEquipment,
    // Item name -> status ("CUMPLE", "NO_CUMPLE", "PENDIENTE")
    val itemStatuses: Map<String, String> = emptyMap(),
    // Item name -> note
    val itemNotes: Map<String, String> = emptyMap(),
    // Item name -> compressed JPEG base64
    val itemPhotos: Map<String, String> = emptyMap(),
    val overallScorePct: Int = 0,
    val summary: String? = null,
    val approvalStatus: String = ApprovalStatus.BORRADOR.name,
    val submittedBy: String? = null,
    val approvedBy: String? = null,
    val approvalNote: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedApprovalStatus: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
}

// --- 7. Pre-nómina y Asistencias + Créditos y Consumos de Personal ---
enum class AttendanceStatus(val label: String) {
    PRESENTE("Presente"),
    RETARDO("Retardo"),
    FALTA("Falta"),
    DESCANSO("Descanso"),
    INCAPACIDAD("Incapacidad");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENTE
    }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val date: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val jobPosition: String = JobPosition.COCINERO.name,
    val status: String = AttendanceStatus.PRESENTE.name,
    val dailyWage: Double = 0.0,
    val extraPay: Double = 0.0,
    val deduction: Double = 0.0,
    val notes: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus get() = AttendanceStatus.fromRaw(status)
    val parsedPosition: JobPosition get() = JobPosition.fromRaw(jobPosition)
    val netDayPay: Double
        get() = when (parsedStatus) {
            AttendanceStatus.FALTA, AttendanceStatus.INCAPACIDAD -> 0.0
            else -> (dailyWage + extraPay - deduction).coerceAtLeast(0.0)
        }
}

enum class StaffCreditType(val label: String) {
    CONSUMO("Consumo de alimentos"),
    CREDITO("Préstamo / Crédito"),
    ABONO("Abono / Descuento");

    companion object {
        fun fromRaw(raw: String?): StaffCreditType =
            entries.firstOrNull { it.name == raw } ?: CONSUMO
    }
}

@Keep
@IgnoreExtraProperties
data class StaffCredit(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val date: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val type: String = StaffCreditType.CONSUMO.name,
    val concept: String = "",
    val amount: Double = 0.0,
    val settled: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: StaffCreditType get() = StaffCreditType.fromRaw(type)
}

// --- 8. Tareas con Asignación, Traspaso (Handoff) y Evidencia Fotográfica ---
enum class WorkTaskStatus(val label: String) {
    PENDIENTE("Pendiente"),
    EN_PROCESO("En proceso"),
    TRASPASADA("Traspasada"),
    COMPLETADA("Completada");

    companion object {
        fun fromRaw(raw: String?): WorkTaskStatus =
            entries.firstOrNull { it.name == raw } ?: PENDIENTE
    }
}

@Keep
@IgnoreExtraProperties
data class WorkTask(
    @DocumentId val id: String = "",
    val unitId: String = "dk_box",
    val title: String = "",
    val description: String = "",
    val assignedBy: String = "",
    val assignedTo: String = "",
    val dueDate: String = "",
    val priority: String = "MEDIA", // ALTA, MEDIA, BAJA
    val status: String = WorkTaskStatus.PENDIENTE.name,
    val transferHistory: List<String> = emptyList(),
    val evidencePhotoBase64: String? = null,
    val completionNote: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: WorkTaskStatus get() = WorkTaskStatus.fromRaw(status)
}
