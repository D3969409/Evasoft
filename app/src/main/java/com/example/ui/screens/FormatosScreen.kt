package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Employee
import com.example.data.FormRecord
import com.example.data.FormStatus
import com.example.data.FormTemplateType
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge

@Composable
fun FormatosScreen(
    currentUserName: String,
    isSuperAdmin: Boolean,
    canApprove: Boolean = isSuperAdmin,
    formRecordsState: UiState<List<FormRecord>>,
    employees: List<Employee>,
    isBusy: Boolean,
    onSaveFormRecord: (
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
    ) -> Unit,
    onUpdateStatus: (String, FormStatus) -> Unit,
    onSubmitForApproval: (FormRecord) -> Unit = {},
    onDeleteForm: (String) -> Unit,
    onExportFormPdf: (FormRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<FormStatus?>(null) }
    var activeEditorTemplate by remember { mutableStateOf<FormTemplateType?>(null) }
    var editingRecord by remember { mutableStateOf<FormRecord?>(null) }

    val records = (formRecordsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(records, searchQuery, selectedStatus) {
        records.filter { rec ->
            val matchStatus = selectedStatus == null || rec.parsedStatus == selectedStatus
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                rec.title.lowercase().contains(q) ||
                rec.folioCode.lowercase().contains(q) ||
                rec.department.lowercase().contains(q) ||
                rec.preparedBy.lowercase().contains(q) ||
                rec.parsedTemplate.label.lowercase().contains(q)
            matchStatus && matchQuery
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_forms_banner),
                        contentDescription = "Formatos y Checklists de Grupo Evasoft",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF071A2F).copy(alpha = 0.92f),
                                        Color(0xFF071A2F).copy(alpha = 0.25f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Formatos y Plantillas",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "${records.size} registros guardados • ${records.count { it.parsedStatus == FormStatus.APROBADO }} aprobados",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCCFBF1)
                        )
                        Text(
                            text = "Llena formatos operativos, firma digitalmente y exporta PDF.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            // Template Launcher Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "Crear desde plantilla oficial")
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(FormTemplateType.entries) { template ->
                            TemplateQuickCard(
                                template = template,
                                onClick = {
                                    editingRecord = null
                                    activeEditorTemplate = template
                                }
                            )
                        }
                    }
                }
            }

            // Search & Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar por código, título o responsable...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forms_search_input"),
                        shape = MaterialTheme.shapes.medium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedStatus == null,
                                onClick = { selectedStatus = null },
                                label = { Text("Todos (${records.size})") }
                            )
                        }
                        items(FormStatus.entries) { status ->
                            FilterChip(
                                selected = selectedStatus == status,
                                onClick = { selectedStatus = if (selectedStatus == status) null else status },
                                label = { Text(status.label) }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Registros recientes (${filtered.size})")
            }

            when (formRecordsState) {
                UiState.Loading -> item { LoadingStateView() }
                is UiState.Error -> item { ErrorStateView(message = formRecordsState.message) }
                is UiState.Success -> {
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "Sin formatos aquí",
                                subtitle = "Selecciona cualquiera de las 6 plantillas oficiales para llenar un nuevo formato y exportarlo en PDF.",
                                actionLabel = "Nuevo formato",
                                onAction = {
                                    editingRecord = null
                                    activeEditorTemplate = FormTemplateType.BITACORA_DIARIA
                                }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { record ->
                            FormRecordCard(
                                record = record,
                                isSuperAdmin = isSuperAdmin,
                                canApprove = canApprove,
                                isBusy = isBusy,
                                onEdit = {
                                    editingRecord = record
                                    activeEditorTemplate = record.parsedTemplate
                                },
                                onExportPdf = { onExportFormPdf(record) },
                                onChangeStatus = { next -> onUpdateStatus(record.id, next) },
                                onSubmitForApproval = { onSubmitForApproval(record) },
                                onDelete = { onDeleteForm(record.id) }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingRecord = null
                activeEditorTemplate = FormTemplateType.VIATICOS
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("forms_add_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Nuevo formato")
        }
    }

    val templateToOpen = activeEditorTemplate
    if (templateToOpen != null) {
        FormatEditorDialog(
            template = templateToOpen,
            existingRecord = editingRecord,
            defaultPreparedBy = currentUserName,
            employees = employees,
            onDismiss = {
                activeEditorTemplate = null
                editingRecord = null
            },
            onSave = { title, dept, preparedBy, recordDate, status, fields, checklist, obs, signed ->
                onSaveFormRecord(
                    editingRecord?.id,
                    templateToOpen,
                    editingRecord?.folioCode,
                    title,
                    dept,
                    preparedBy,
                    recordDate,
                    status,
                    fields,
                    checklist,
                    obs,
                    signed
                )
                activeEditorTemplate = null
                editingRecord = null
            }
        )
    }
}

@Composable
private fun TemplateQuickCard(
    template: FormTemplateType,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .width(164.dp)
            .testTag("template_card_${template.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = templateIcon(template),
                        contentDescription = template.label,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = template.shortLabel,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FormRecordCard(
    record: FormRecord,
    isSuperAdmin: Boolean,
    canApprove: Boolean,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onExportPdf: () -> Unit,
    onChangeStatus: (FormStatus) -> Unit,
    onSubmitForApproval: () -> Unit,
    onDelete: () -> Unit
) {
    val template = record.parsedTemplate
    val totalChecks = template.defaultChecklistItems.size
    val doneChecks = record.checklistCompletedCount

    Card(
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("form_record_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = templateIcon(template),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${record.folioCode} • ${template.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${record.preparedBy} • ${record.department} • ${record.recordDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = record.parsedStatus.label,
                    color = formStatusColor(record.parsedStatus)
                )
            }

            if (!record.approvedBy.isNullOrBlank() || !record.approvalNote.isNullOrBlank()) {
                val info = buildString {
                    if (!record.approvedBy.isNullOrBlank()) {
                        append(if (record.parsedStatus == FormStatus.OBSERVADO) "Rechazó: ${record.approvedBy}" else "Aprobó: ${record.approvedBy}")
                    }
                    if (!record.approvalNote.isNullOrBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(record.approvalNote)
                    }
                }
                Text(
                    text = info,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.parsedStatus == FormStatus.OBSERVADO) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (record.signatureConfirmed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Checklist $doneChecks/$totalChecks" + if (record.signatureConfirmed) " • Firmado" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (record.parsedStatus == FormStatus.BORRADOR || record.parsedStatus == FormStatus.OBSERVADO) {
                        TextButton(onClick = onSubmitForApproval, enabled = !isBusy) {
                            Text(if (record.parsedStatus == FormStatus.OBSERVADO) "Reenviar" else "Enviar")
                        }
                    } else if (record.parsedStatus == FormStatus.ENVIADO && canApprove) {
                        TextButton(onClick = { onChangeStatus(FormStatus.APROBADO) }, enabled = !isBusy) {
                            Text("Aprobar")
                        }
                    }
                    IconButton(onClick = onExportPdf, enabled = !isBusy) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = "Exportar PDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onEdit, enabled = !isBusy) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar formato",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSuperAdmin) {
                        IconButton(onClick = onDelete, enabled = !isBusy) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar formato",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

fun templateIcon(template: FormTemplateType): ImageVector = when (template) {
    FormTemplateType.VIATICOS -> Icons.Rounded.ReceiptLong
    FormTemplateType.ORDEN_SERVICIO -> Icons.Rounded.SupportAgent
    FormTemplateType.BITACORA_DIARIA -> Icons.Rounded.Today
    FormTemplateType.CHECKLIST_APERTURA -> Icons.Rounded.Checklist
    FormTemplateType.ENTREGA_EQUIPO -> Icons.Rounded.LaptopMac
    FormTemplateType.MINUTA_REUNION -> Icons.Rounded.Groups
}

@Composable
fun formStatusColor(status: FormStatus): Color = when (status) {
    FormStatus.BORRADOR -> MaterialTheme.colorScheme.outline
    FormStatus.ENVIADO -> MaterialTheme.colorScheme.primary
    FormStatus.APROBADO -> MaterialTheme.colorScheme.secondary
    FormStatus.OBSERVADO -> MaterialTheme.colorScheme.error
}
