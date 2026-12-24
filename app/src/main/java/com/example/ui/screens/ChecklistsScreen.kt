package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccessLevel
import com.example.data.ActiveMemberSession
import com.example.data.BusinessUnit
import com.example.data.ChecklistSectionDef
import com.example.data.DefaultOrgCatalog
import com.example.data.FinanceEngine
import com.example.data.ShiftChecklist
import com.example.data.ShiftChecklistType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChecklistsScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    checklists: List<ShiftChecklist>,
    isBusy: Boolean = false,
    onSaveChecklist: (ShiftChecklist) -> Unit,
    onExportPdf: (ShiftChecklist, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf<ShiftChecklistType?>(null) }
    var editingChecklist by remember { mutableStateOf<ShiftChecklist?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val defaultUnitId = if (session.unitId == DefaultOrgCatalog.ALL_UNITS_ID) "dk_box" else session.unitId
    val canReview = session.accessLevel.canAccess(AccessLevel.JEFATURA)
    val canPickUnit = session.accessLevel.canAccess(AccessLevel.GERENCIA)

    val filtered = remember(checklists, selectedFilter) {
        if (selectedFilter == null) checklists else checklists.filter { it.parsedType == selectedFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingChecklist = null
                    showEditor = true
                },
                modifier = Modifier.testTag("add_checklist_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nuevo checklist")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("Todos") }
                )
                ShiftChecklistType.entries.forEach { t ->
                    FilterChip(
                        selected = selectedFilter == t,
                        onClick = { selectedFilter = t },
                        label = { Text("${t.label} (${t.totalCount})") }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    title = "Sin checklists registrados",
                    subtitle = "Usa los formatos oficiales de Apertura (8:00–4:50 pm), Intermedio (4:00–9:30 pm) y Cierre.",
                    actionLabel = "Llenar checklist",
                    onAction = {
                        editingChecklist = null
                        showEditor = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { chk ->
                        val uName = units.firstOrNull { it.id == chk.unitId }?.name
                            ?: DefaultOrgCatalog.unitName(chk.unitId)
                        val total = chk.parsedType.totalCount
                        val done = chk.doneCount.coerceAtMost(total)
                        val fraction = if (total > 0) done.toFloat() / total else 0f
                        val isComplete = done >= total
                        val isReviewed = !chk.reviewedBy.isNullOrBlank()

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checklist_card"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${chk.parsedType.label} • $uName",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = chk.parsedType.template.schedule,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusBadge(
                                        text = "$done / $total",
                                        color = if (isComplete) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.tertiary
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = if (isComplete) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary
                                )

                                val dayPart = chk.dayLabel?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                Text(
                                    text = "${chk.date}$dayPart • Entregó: ${chk.completedBy}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (isReviewed) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = "Revisado",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Revisó y autorizó: ${chk.reviewedBy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }

                                if (!chk.notes.isNullOrBlank()) {
                                    Text(
                                        text = chk.notes,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            editingChecklist = chk
                                            showEditor = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isComplete) "Ver" else "Continuar")
                                    }
                                    if (canReview && !isReviewed) {
                                        OutlinedButton(
                                            onClick = {
                                                onSaveChecklist(chk.copy(reviewedBy = session.displayName))
                                            },
                                            enabled = !isBusy
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Autorizar")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onExportPdf(chk, uName) },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Exportar PDF", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PDF")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        ShiftChecklistEditorSheet(
            existing = editingChecklist,
            canPickUnit = canPickUnit,
            canReview = canReview,
            defaultUnitId = defaultUnitId,
            defaultPersonName = session.displayName,
            initialType = selectedFilter ?: ShiftChecklistType.APERTURA,
            units = units,
            onDismiss = {
                showEditor = false
                editingChecklist = null
            },
            onSave = {
                onSaveChecklist(it)
                showEditor = false
                editingChecklist = null
            }
        )
    }
}

private fun currentDayNameEs(): String {
    val fmt = SimpleDateFormat("EEEE", Locale("es", "MX"))
    return fmt.format(Date()).replaceFirstChar { it.uppercase() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShiftChecklistEditorSheet(
    existing: ShiftChecklist?,
    canPickUnit: Boolean,
    canReview: Boolean,
    defaultUnitId: String,
    defaultPersonName: String,
    initialType: ShiftChecklistType,
    units: List<BusinessUnit>,
    onDismiss: () -> Unit,
    onSave: (ShiftChecklist) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var unitId by remember(existing) { mutableStateOf(existing?.unitId ?: defaultUnitId) }
    var type by remember(existing) { mutableStateOf(existing?.parsedType ?: initialType) }
    var date by remember(existing) { mutableStateOf(existing?.date ?: FinanceEngine.todayStr()) }
    var dayLabel by remember(existing) { mutableStateOf(existing?.dayLabel ?: currentDayNameEs()) }
    var completedBy by remember(existing) { mutableStateOf(existing?.completedBy ?: defaultPersonName) }
    var reviewedBy by remember(existing) { mutableStateOf(existing?.reviewedBy.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

    val template = remember(type) { type.template }
    val checks = remember(existing, type) {
        mutableStateMapOf<String, Boolean>().apply {
            template.allItems.forEach { item ->
                val isChecked = if (existing != null && existing.parsedType == type) {
                    existing.isItemChecked(item)
                } else {
                    false
                }
                put(item.id, isChecked)
            }
        }
    }

    val expandedSections = remember(type) {
        mutableStateMapOf<String, Boolean>().apply {
            template.sections.forEachIndexed { idx, sec ->
                put(sec.timeBadge + sec.title, type != ShiftChecklistType.APERTURA || idx < 3)
            }
        }
    }

    val doneCount = checks.values.count { it }
    val totalCount = template.totalCount

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(template.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${template.subtitle} • ${template.schedule}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Progress summary pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Avance del turno: $doneCount / $totalCount",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${if (totalCount > 0) (doneCount * 100 / totalCount) else 0}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (totalCount > 0) doneCount.toFloat() / totalCount else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }

            if (existing == null) {
                if (canPickUnit) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        units.forEach { u ->
                            FilterChip(
                                selected = unitId == u.id,
                                onClick = { unitId = u.id },
                                label = { Text(u.shortName) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShiftChecklistType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text("${t.label} (${t.totalCount})") }
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Fecha") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dayLabel,
                    onValueChange = { dayLabel = it },
                    label = { Text("Día") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = completedBy,
                onValueChange = { completedBy = it },
                label = { Text(template.responsibleFieldLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Sections by time block
            template.sections.forEach { section ->
                val secKey = section.timeBadge + section.title
                val isExpanded = expandedSections[secKey] == true
                ChecklistSectionCard(
                    section = section,
                    isExpanded = isExpanded,
                    checks = checks,
                    onToggleExpand = { expandedSections[secKey] = !isExpanded },
                    onToggleItem = { id, checked -> checks[id] = checked },
                    onToggleAllInSection = { markAll ->
                        section.items.forEach { checks[it.id] = markAll }
                    }
                )
            }

            // Policy callout box (Compra de Insumos / Apoyo en Equipo)
            if (!template.policyTitle.isNullOrBlank() && !template.policyText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = template.policyTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = template.policyText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(template.notesLabel) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (canReview) {
                OutlinedTextField(
                    value = reviewedBy,
                    onValueChange = { reviewedBy = it },
                    label = { Text("Revisó y autorizó (Sub jefa / Jefa de cocina)") },
                    singleLine = true,
                    placeholder = { Text(defaultPersonName) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        onSave(
                            ShiftChecklist(
                                id = existing?.id.orEmpty(),
                                unitId = unitId,
                                type = type.name,
                                date = date.trim().ifBlank { FinanceEngine.todayStr() },
                                dayLabel = dayLabel.trim().ifBlank { null },
                                checkedItems = checks.toMap(),
                                notes = notes.trim().ifBlank { null },
                                completedBy = completedBy.trim().ifBlank { defaultPersonName },
                                reviewedBy = reviewedBy.trim().ifBlank { null },
                                createdBy = existing?.createdBy.orEmpty(),
                                createdAt = existing?.createdAt
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_checklist_button")
                ) {
                    Text(if (existing != null) "Actualizar" else "Guardar checklist")
                }
            }
        }
    }
}

@Composable
private fun ChecklistSectionCard(
    section: ChecklistSectionDef,
    isExpanded: Boolean,
    checks: Map<String, Boolean>,
    onToggleExpand: () -> Unit,
    onToggleItem: (String, Boolean) -> Unit,
    onToggleAllInSection: (Boolean) -> Unit
) {
    val secDone = section.items.count { checks[it.id] == true }
    val secTotal = section.items.size
    val allDone = secDone == secTotal

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (allDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = section.timeBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (allDone) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (!section.subtitle.isNullOrBlank()) {
                        Text(
                            text = section.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "$secDone/$secTotal",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (allDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Contraer bloque" else "Expandir bloque"
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(start = 8.dp, end = 12.dp, bottom = 8.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onToggleAllInSection(!allDone) }) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (allDone) "Desmarcar bloque" else "Marcar bloque")
                        }
                    }

                    var lastGroup: String? = null
                    section.items.forEach { item ->
                        if (item.subGroup != null && item.subGroup != lastGroup) {
                            lastGroup = item.subGroup
                            Text(
                                text = item.subGroup,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp)
                            )
                        }
                        val checked = checks[item.id] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleItem(item.id, !checked) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleItem(item.id, it) }
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (!item.detail.isNullOrBlank()) {
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
