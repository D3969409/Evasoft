package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActiveMemberSession
import com.example.data.ApprovalStatus
import com.example.data.BusinessUnit
import com.example.data.CashPreliminaryCard
import com.example.data.CedisOrder
import com.example.data.DailyValuesCut
import com.example.data.DefaultOrgCatalog
import com.example.data.FormRecord
import com.example.data.ShiftChecklist
import com.example.data.SupervisionVisit
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.formatMxn
import com.example.util.ImageCompressor

enum class ApprovalDocType(val label: String, val collectionName: String) {
    CORTE_DIA("Corte del día", "dailyCuts"),
    PRELIMINAR("Preliminar", "preliminaryCuts"),
    CEDIS("Pedido CEDIS", "cedisOrders"),
    CHECKLIST("Checklist", "shiftChecklists"),
    SUPERVISION("Supervisión", "supervisionVisits"),
    FORMATO("Formato", "formRecords")
}

private data class ApprovalInboxItem(
    val docType: ApprovalDocType,
    val docId: String,
    val title: String,
    val subtitle: String,
    val detail: String,
    val date: String,
    val submittedBy: String?,
    val approvedBy: String?,
    val approvalNote: String?,
    val status: ApprovalStatus,
    val photos: Map<String, String> = emptyMap(),
    val onExportPdf: (() -> Unit)? = null
)

@Composable
fun AprobacionesScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    dailyCuts: List<DailyValuesCut>,
    preliminaryCuts: List<CashPreliminaryCard>,
    cedisOrders: List<CedisOrder>,
    checklists: List<ShiftChecklist>,
    supervisionVisits: List<SupervisionVisit>,
    formRecords: List<FormRecord>,
    isBusy: Boolean,
    onDecide: (collectionName: String, docId: String, approved: Boolean, note: String?) -> Unit,
    onExportDailyPdf: (DailyValuesCut, String) -> Unit,
    onExportPrelimPdf: (CashPreliminaryCard, String) -> Unit,
    onExportCedisPdf: (CedisOrder, String) -> Unit,
    onExportChecklistPdf: (ShiftChecklist, String) -> Unit,
    onExportFormPdf: (FormRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<ApprovalStatus?>(ApprovalStatus.ENVIADO) }
    var typeFilter by remember { mutableStateOf<ApprovalDocType?>(null) }
    var decisionTarget by remember { mutableStateOf<Pair<ApprovalInboxItem, Boolean>?>(null) }

    fun unitName(unitId: String): String =
        units.firstOrNull { it.id == unitId }?.name ?: DefaultOrgCatalog.unitName(unitId)

    val allItems = remember(dailyCuts, preliminaryCuts, cedisOrders, checklists, supervisionVisits, formRecords, units) {
        buildList {
            dailyCuts.forEach { cut ->
                val uName = unitName(cut.unitId)
                add(
                    ApprovalInboxItem(
                        docType = ApprovalDocType.CORTE_DIA,
                        docId = cut.id,
                        title = "${cut.folioCode} • $uName",
                        subtitle = "${cut.date} • Turno ${cut.shift} • Entregó: ${cut.deliveredBy}",
                        detail = "Venta: ${formatMxn(cut.grossSalesTotal)} • Efectivo: ${formatMxn(cut.cashReceivedTotal)} • Gastos: ${formatMxn(cut.expensesTotal)}",
                        date = cut.date,
                        submittedBy = cut.submittedBy,
                        approvedBy = cut.approvedBy,
                        approvalNote = cut.approvalNote,
                        status = cut.parsedApprovalStatus,
                        onExportPdf = { onExportDailyPdf(cut, uName) }
                    )
                )
            }
            preliminaryCuts.forEach { card ->
                val uName = unitName(card.unitId)
                add(
                    ApprovalInboxItem(
                        docType = ApprovalDocType.PRELIMINAR,
                        docId = card.id,
                        title = "${card.folioCode} • $uName",
                        subtitle = "${card.date} • Turno ${card.shift} • Entrega: ${card.deliveredBy}",
                        detail = "Apertura: ${formatMxn(card.openingCash)} • Efectivo entregado: ${formatMxn(card.closingCashDelivered)}",
                        date = card.date,
                        submittedBy = card.submittedBy,
                        approvedBy = card.approvedBy,
                        approvalNote = card.approvalNote,
                        status = card.parsedApprovalStatus,
                        onExportPdf = { onExportPrelimPdf(card, uName) }
                    )
                )
            }
            cedisOrders.forEach { order ->
                val uName = unitName(order.unitId)
                add(
                    ApprovalInboxItem(
                        docType = ApprovalDocType.CEDIS,
                        docId = order.id,
                        title = "${order.folioCode} • $uName",
                        subtitle = "Solicitud: ${order.requestDate} • Solicitó: ${order.requestedBy}",
                        detail = "${order.requestedItemCount} insumos • ${"%.1f".format(order.totalMermasCount)} mermas • Costo est.: ${formatMxn(order.estimatedTotalCost)}",
                        date = order.requestDate,
                        submittedBy = order.submittedBy,
                        approvedBy = order.approvedBy,
                        approvalNote = order.approvalNote,
                        status = order.parsedApprovalStatus,
                        onExportPdf = { onExportCedisPdf(order, uName) }
                    )
                )
            }
            checklists.forEach { chk ->
                val uName = unitName(chk.unitId)
                add(
                    ApprovalInboxItem(
                        docType = ApprovalDocType.CHECKLIST,
                        docId = chk.id,
                        title = "${chk.parsedType.label} • $uName",
                        subtitle = "${chk.date} • Entregó: ${chk.completedBy}",
                        detail = "Avance: ${chk.doneCount}/${chk.parsedType.totalCount} • ${chk.evidencePhotos.size} foto(s) de evidencia",
                        date = chk.date,
                        submittedBy = chk.submittedBy,
                        approvedBy = chk.approvedBy,
                        approvalNote = chk.approvalNote,
                        status = chk.parsedApprovalStatus,
                        photos = chk.evidencePhotos,
                        onExportPdf = { onExportChecklistPdf(chk, uName) }
                    )
                )
            }
            supervisionVisits.forEach { v ->
                val uName = unitName(v.unitId)
                add(
                    ApprovalInboxItem(
                        docType = ApprovalDocType.SUPERVISION,
                        docId = v.id,
                        title = "Supervisión • $uName",
                        subtitle = "${v.date} • Supervisó: ${v.supervisorName}",
                        detail = "Cumplimiento: ${v.overallScorePct}% • ${v.itemPhotos.size} foto(s)",
                        date = v.date,
                        submittedBy = v.submittedBy,
                        approvedBy = v.approvedBy,
                        approvalNote = v.approvalNote,
                        status = v.parsedApprovalStatus,
                        photos = v.itemPhotos
                    )
                )
            }
            formRecords.forEach { rec ->
                add(
                    ApprovalInboxItem(
                        docType = ApprovalDocType.FORMATO,
                        docId = rec.id,
                        title = "${rec.folioCode} • ${rec.title}",
                        subtitle = "${rec.recordDate} • ${rec.preparedBy} (${rec.department})",
                        detail = "${rec.parsedTemplate.shortLabel} • ${if (rec.signatureConfirmed) "Firmado" else "Sin firma"}",
                        date = rec.recordDate,
                        submittedBy = rec.submittedBy,
                        approvedBy = rec.approvedBy,
                        approvalNote = rec.approvalNote,
                        status = rec.parsedApprovalStatus,
                        onExportPdf = { onExportFormPdf(rec) }
                    )
                )
            }
        }.sortedByDescending { it.date }
    }

    val pendingCount = allItems.count { it.status == ApprovalStatus.ENVIADO }
    val filtered = remember(allItems, statusFilter, typeFilter) {
        allItems.filter {
            (statusFilter == null || it.status == statusFilter) &&
                (typeFilter == null || it.docType == typeFilter)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Bandeja de revisión y autorización ($pendingCount por aprobar)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Solo Dirección General y Gerencia Administrativa pueden aprobar o rechazar documentos enviados.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = statusFilter == ApprovalStatus.ENVIADO,
                onClick = { statusFilter = ApprovalStatus.ENVIADO },
                label = { Text("Por aprobar ($pendingCount)") }
            )
            FilterChip(
                selected = statusFilter == ApprovalStatus.APROBADO,
                onClick = { statusFilter = ApprovalStatus.APROBADO },
                label = { Text("Aprobados") }
            )
            FilterChip(
                selected = statusFilter == ApprovalStatus.RECHAZADO,
                onClick = { statusFilter = ApprovalStatus.RECHAZADO },
                label = { Text("Rechazados") }
            )
            FilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = { Text("Todos") }
            )
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("Todo tipo") })
            ApprovalDocType.entries.forEach { t ->
                FilterChip(selected = typeFilter == t, onClick = { typeFilter = t }, label = { Text(t.label) })
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                title = "Sin documentos en esta vista",
                subtitle = if (statusFilter == ApprovalStatus.ENVIADO) {
                    "No hay formatos, cortes, pedidos CEDIS ni checklists pendientes por aprobar."
                } else {
                    "Cambia el filtro para consultar otros registros enviados."
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { "${it.docType.collectionName}_${it.docId}" }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("approval_item_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.docType.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(text = item.title, style = MaterialTheme.typography.titleSmall)
                                }
                                ApprovalStatusBadge(status = item.status)
                            }
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(text = item.detail, style = MaterialTheme.typography.bodyMedium)

                            if (!item.submittedBy.isNullOrBlank()) {
                                Text(
                                    text = "Enviado por: ${item.submittedBy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!item.approvedBy.isNullOrBlank()) {
                                Text(
                                    text = "${if (item.status == ApprovalStatus.APROBADO) "Aprobó" else "Rechazó"}: ${item.approvedBy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.status == ApprovalStatus.APROBADO) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                )
                            }
                            if (!item.approvalNote.isNullOrBlank()) {
                                Text(
                                    text = "Nota: ${item.approvalNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (item.photos.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text("${item.photos.size} evidencia(s) fotográfica(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item.photos.entries.take(6).forEach { (lbl, b64) ->
                                        val bmp = remember(b64) { ImageCompressor.decodeBase64ToBitmap(b64) }
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Evidencia $lbl",
                                                modifier = Modifier
                                                    .size(60.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item.onExportPdf?.let { export ->
                                    OutlinedButton(onClick = export, enabled = !isBusy) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Ver PDF", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF")
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (session.canApproveDocuments && item.status == ApprovalStatus.ENVIADO) {
                                    OutlinedButton(
                                        onClick = { decisionTarget = item to false },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = "Rechazar", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Rechazar")
                                    }
                                    Button(
                                        onClick = { decisionTarget = item to true },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("approve_doc_button")
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Aprobar", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Aprobar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    decisionTarget?.let { (item, approve) ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { decisionTarget = null },
            title = { Text(if (approve) "Aprobar documento" else "Rechazar con observación") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${item.docType.label}: ${item.title}", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(if (approve) "Comentario (opcional)" else "Motivo del rechazo") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDecide(item.docType.collectionName, item.docId, approve, note.ifBlank { null })
                        decisionTarget = null
                    },
                    enabled = approve || note.isNotBlank()
                ) { Text(if (approve) "Confirmar aprobación" else "Confirmar rechazo") }
            },
            dismissButton = {
                TextButton(onClick = { decisionTarget = null }) { Text("Cancelar") }
            }
        )
    }
}
