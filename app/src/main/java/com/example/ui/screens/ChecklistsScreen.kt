package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AccessLevel
import com.example.data.ActiveMemberSession
import com.example.data.ApprovalStatus
import com.example.data.BusinessUnit
import com.example.data.ChecklistSectionDef
import com.example.data.DefaultOrgCatalog
import com.example.data.FinanceEngine
import com.example.data.ShiftChecklist
import com.example.data.ShiftChecklistType
import com.example.ui.components.ApprovalFooterRow
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.util.ImageCompressor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MAX_CHECKLIST_PHOTOS = 8

@Composable
fun ChecklistsScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    checklists: List<ShiftChecklist>,
    isBusy: Boolean = false,
    onSaveChecklist: (ShiftChecklist) -> Unit,
    onSubmitForApproval: (ShiftChecklist) -> Unit = {},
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
                    subtitle = "Usa los formatos oficiales de Apertura, Intermedio y Cierre con evidencias fotográficas.",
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
                                    verticalAlignment = Alignment.Top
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
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusBadge(
                                            text = "$done / $total",
                                            color = if (isComplete) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.tertiary
                                        )
                                        ApprovalStatusBadge(status = chk.parsedApprovalStatus)
                                    }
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

                                if (chk.evidencePhotos.isNotEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.PhotoLibrary,
                                            contentDescription = "Evidencias fotográficas",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${chk.evidencePhotos.size} foto(s) de evidencia",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        chk.evidencePhotos.forEach { (label, b64) ->
                                            val bmp = remember(b64) { ImageCompressor.decodeBase64ToBitmap(b64) }
                                            if (bmp != null) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = "Evidencia $label",
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(RoundedCornerShape(8.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                    Text(
                                                        text = label.take(12),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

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
                                            Text("Revisar")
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

                                ApprovalFooterRow(
                                    status = chk.parsedApprovalStatus,
                                    approvedBy = chk.approvedBy,
                                    approvalNote = chk.approvalNote,
                                    isBusy = isBusy,
                                    onSendForApproval = { onSubmitForApproval(chk) }
                                )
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var unitId by remember(existing) { mutableStateOf(existing?.unitId ?: defaultUnitId) }
    var type by remember(existing) { mutableStateOf(existing?.parsedType ?: initialType) }
    var date by remember(existing) { mutableStateOf(existing?.date ?: FinanceEngine.todayStr()) }
    var dayLabel by remember(existing) { mutableStateOf(existing?.dayLabel ?: currentDayNameEs()) }
    var completedBy by remember(existing) { mutableStateOf(existing?.completedBy ?: defaultPersonName) }
    var reviewedBy by remember(existing) { mutableStateOf(existing?.reviewedBy.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var photoTargetKey by remember { mutableStateOf("General") }
    var photoMessage by remember { mutableStateOf<String?>(null) }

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

    val photos = remember(existing) {
        mutableStateMapOf<String, String>().apply {
            existing?.evidencePhotos?.forEach { (k, v) -> put(k, v) }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                if (photos.size >= MAX_CHECKLIST_PHOTOS && !photos.containsKey(photoTargetKey)) {
                    photoMessage = "Máximo $MAX_CHECKLIST_PHOTOS fotos por checklist."
                    return@launch
                }
                photoMessage = "Comprimiendo foto..."
                ImageCompressor.compressUriToBase64(context, uri)
                    .onSuccess { b64 ->
                        val uniqueKey = if (photoTargetKey == "General") {
                            var idx = 1
                            while (photos.containsKey("General #$idx")) idx++
                            "General #$idx"
                        } else photoTargetKey
                        photos[uniqueKey] = b64
                        photoMessage = null
                    }
                    .onFailure {
                        photoMessage = "Error al comprimir imagen: ${it.localizedMessage}"
                    }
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

            // Sections by time block with per-block photo button
            template.sections.forEach { section ->
                val secKey = section.timeBadge + section.title
                val isExpanded = expandedSections[secKey] == true
                ChecklistSectionCard(
                    section = section,
                    isExpanded = isExpanded,
                    checks = checks,
                    sectionPhotoBase64 = photos[section.timeBadge],
                    onToggleExpand = { expandedSections[secKey] = !isExpanded },
                    onToggleItem = { id, checked -> checks[id] = checked },
                    onToggleAllInSection = { markAll ->
                        section.items.forEach { checks[it.id] = markAll }
                    },
                    onAttachPhoto = {
                        photoTargetKey = section.timeBadge
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            }

            // General evidence photo gallery
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Evidencias fotográficas (${photos.size}/$MAX_CHECKLIST_PHOTOS)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        OutlinedButton(
                            onClick = {
                                photoTargetKey = "General"
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = photos.size < MAX_CHECKLIST_PHOTOS,
                            modifier = Modifier.testTag("checklist_add_photo_button")
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = "Subir evidencia", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Agregar")
                        }
                    }
                    if (!photoMessage.isNullOrBlank()) {
                        Text(photoMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (photos.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            photos.toMap().forEach { (key, b64) ->
                                val bmp = remember(b64) { ImageCompressor.decodeBase64ToBitmap(b64) }
                                if (bmp != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Evidencia $key",
                                                modifier = Modifier
                                                    .size(84.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                modifier = Modifier.align(Alignment.TopEnd)
                                            ) {
                                                IconButton(
                                                    onClick = { photos.remove(key) }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "Quitar foto",
                                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = key.take(14),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Adjunta fotos de limpieza, montaje, mermas o cierre de estación.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onSave(
                            buildChecklist(
                                existing, unitId, type, date, dayLabel,
                                checks.toMap(), photos.toMap(), notes,
                                completedBy, defaultPersonName, reviewedBy,
                                status = existing?.parsedApprovalStatus ?: ApprovalStatus.BORRADOR,
                                submittedBy = existing?.submittedBy
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_checklist_button")
                ) {
                    Text("Guardar")
                }
                Button(
                    onClick = {
                        onSave(
                            buildChecklist(
                                existing, unitId, type, date, dayLabel,
                                checks.toMap(), photos.toMap(), notes,
                                completedBy, defaultPersonName, reviewedBy,
                                status = ApprovalStatus.ENVIADO,
                                submittedBy = defaultPersonName
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("submit_checklist_button")
                ) {
                    Text("Guardar y enviar")
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Cancelar")
            }
        }
    }
}

private fun buildChecklist(
    existing: ShiftChecklist?,
    unitId: String,
    type: ShiftChecklistType,
    date: String,
    dayLabel: String,
    checks: Map<String, Boolean>,
    photos: Map<String, String>,
    notes: String,
    completedBy: String,
    defaultPersonName: String,
    reviewedBy: String,
    status: ApprovalStatus,
    submittedBy: String?
): ShiftChecklist = ShiftChecklist(
    id = existing?.id.orEmpty(),
    unitId = unitId,
    type = type.name,
    date = date.trim().ifBlank { FinanceEngine.todayStr() },
    dayLabel = dayLabel.trim().ifBlank { null },
    checkedItems = checks,
    evidencePhotos = photos,
    notes = notes.trim().ifBlank { null },
    completedBy = completedBy.trim().ifBlank { defaultPersonName },
    reviewedBy = reviewedBy.trim().ifBlank { null },
    approvalStatus = status.name,
    submittedBy = submittedBy,
    approvedBy = if (status == ApprovalStatus.ENVIADO) null else existing?.approvedBy,
    approvalNote = if (status == ApprovalStatus.ENVIADO) null else existing?.approvalNote,
    createdBy = existing?.createdBy.orEmpty(),
    createdAt = existing?.createdAt
)

@Composable
private fun ChecklistSectionCard(
    section: ChecklistSectionDef,
    isExpanded: Boolean,
    checks: Map<String, Boolean>,
    sectionPhotoBase64: String?,
    onToggleExpand: () -> Unit,
    onToggleItem: (String, Boolean) -> Unit,
    onToggleAllInSection: (Boolean) -> Unit,
    onAttachPhoto: () -> Unit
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
                    .padding(horizontal = 12.dp, vertical = 12.dp),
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
                    Text(text = section.title, style = MaterialTheme.typography.labelLarge)
                    if (!section.subtitle.isNullOrBlank()) {
                        Text(
                            text = section.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!sectionPhotoBase64.isNullOrBlank()) {
                    Icon(
                        Icons.Rounded.PhotoLibrary,
                        contentDescription = "Bloque con foto",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onAttachPhoto) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = "Foto del bloque", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (sectionPhotoBase64 != null) "Cambiar foto" else "Subir foto")
                        }
                        TextButton(onClick = { onToggleAllInSection(!allDone) }) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (allDone) "Desmarcar" else "Marcar todo")
                        }
                    }

                    val secBmp = remember(sectionPhotoBase64) { ImageCompressor.decodeBase64ToBitmap(sectionPhotoBase64) }
                    if (secBmp != null) {
                        Image(
                            bitmap = secBmp.asImageBitmap(),
                            contentDescription = "Evidencia de ${section.timeBadge}",
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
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
                                Text(text = item.text, style = MaterialTheme.typography.bodyMedium)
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
