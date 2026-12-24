package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.ActiveMemberSession
import com.example.data.BusinessUnit
import com.example.data.DefaultOrgCatalog
import com.example.data.FinanceEngine
import com.example.data.SupervisionVisit
import com.example.ui.components.ApprovalFooterRow
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.util.ImageCompressor
import kotlinx.coroutines.launch

@Composable
fun SupervisionScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    visits: List<SupervisionVisit>,
    isBusy: Boolean = false,
    onSaveVisit: (SupervisionVisit) -> Unit,
    onSubmitVisit: (SupervisionVisit) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showEditor = true },
                modifier = Modifier.testTag("add_supervision_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nueva visita de supervisión")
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
            Text(
                text = "Equipo industrial (personalizable), limpieza del local y calidad con evidencia fotográfica.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            if (visits.isEmpty()) {
                EmptyStateView(
                    title = "Sin visitas de supervisión",
                    subtitle = "Inspecciona equipos industriales, pisos, paredes, fachada, PEPS y atención al cliente.",
                    actionLabel = "Registrar visita",
                    onAction = { showEditor = true }
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visits, key = { it.id }) { v ->
                        val uName = units.firstOrNull { it.id == v.unitId }?.name ?: DefaultOrgCatalog.unitName(v.unitId)
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(uName, style = MaterialTheme.typography.titleSmall)
                                    StatusBadge(
                                        text = "${v.overallScorePct}% cumplimiento",
                                        color = if (v.overallScorePct >= 85) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Text("${v.date} • Supervisó: ${v.supervisorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${v.equipmentList.size} equipos • ${v.itemPhotos.size} fotos de evidencia", style = MaterialTheme.typography.labelSmall)
                                if (!v.summary.isNullOrBlank()) Text(v.summary, style = MaterialTheme.typography.bodySmall)
                                ApprovalStatusBadge(v.parsedApprovalStatus)
                                ApprovalFooterRow(
                                    status = v.parsedApprovalStatus,
                                    approvedBy = v.approvedBy,
                                    approvalNote = v.approvalNote,
                                    isBusy = isBusy,
                                    onSendForApproval = { onSubmitVisit(v) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        SupervisionVisitSheet(
            supervisorDefault = session.displayName,
            units = units,
            onDismiss = { showEditor = false },
            onSave = { onSaveVisit(it); showEditor = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupervisionVisitSheet(
    supervisorDefault: String,
    units: List<BusinessUnit>,
    onDismiss: () -> Unit,
    onSave: (SupervisionVisit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var unitId by remember { mutableStateOf(units.firstOrNull()?.id ?: "dk_box") }
    var date by remember { mutableStateOf(FinanceEngine.todayStr()) }
    var equipment by remember { mutableStateOf(DefaultOrgCatalog.defaultIndustrialEquipment) }
    var newEquipName by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    val statuses = remember { mutableStateMapOf<String, String>() }
    val notes = remember { mutableStateMapOf<String, String>() }
    val photos = remember { mutableStateMapOf<String, String>() }
    var photoTargetItem by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = photoTargetItem ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                ImageCompressor.compressUriToBase64(context, uri).onSuccess { b64 ->
                    // Keep individual supervision photo compact so multi-photo visit fits safely under Firestore 1 MiB limit
                    if (photos.size < 12 || photos.containsKey(target)) {
                        photos[target] = b64
                    }
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Visita de Supervisión", style = MaterialTheme.typography.headlineSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                units.forEach { u ->
                    FilterChip(selected = unitId == u.id, onClick = { unitId = u.id }, label = { Text(u.shortName) })
                }
            }
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            HorizontalDivider()
            Text("1. Limpieza de Equipo Industrial", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newEquipName,
                    onValueChange = { newEquipName = it },
                    label = { Text("Agregar equipo") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    val clean = newEquipName.trim()
                    if (clean.isNotEmpty() && clean !in equipment) {
                        equipment = equipment + clean
                        newEquipName = ""
                    }
                }) { Text("+") }
            }
            equipment.forEach { item ->
                SupervisionItemRow(
                    title = item,
                    status = statuses[item] ?: "PENDIENTE",
                    note = notes[item] ?: "",
                    photoBase64 = photos[item],
                    onStatus = { statuses[item] = it },
                    onNote = { notes[item] = it },
                    onAddPhoto = {
                        photoTargetItem = item
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            }

            HorizontalDivider()
            Text("2. Limpieza de Local y Calidad", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            DefaultOrgCatalog.defaultLocalAndQualityChecks.forEach { item ->
                SupervisionItemRow(
                    title = item,
                    status = statuses[item] ?: "PENDIENTE",
                    note = notes[item] ?: "",
                    photoBase64 = photos[item],
                    onStatus = { statuses[item] = it },
                    onNote = { notes[item] = it },
                    onAddPhoto = {
                        photoTargetItem = item
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
            }

            OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Resumen / hallazgos generales") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        onSave(
                            SupervisionVisit(
                                unitId = unitId,
                                date = date.trim().ifBlank { FinanceEngine.todayStr() },
                                supervisorName = supervisorDefault,
                                equipmentList = equipment,
                                itemStatuses = statuses.toMap(),
                                itemNotes = notes.filterValues { it.isNotBlank() },
                                itemPhotos = photos.toMap(),
                                summary = summary.ifBlank { null }
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("save_supervision_button")
                ) { Text("Guardar visita") }
            }
        }
    }
}

@Composable
private fun SupervisionItemRow(
    title: String,
    status: String,
    note: String,
    photoBase64: String?,
    onStatus: (String) -> Unit,
    onNote: (String) -> Unit,
    onAddPhoto: () -> Unit
) {
    val bmp = remember(photoBase64) { ImageCompressor.decodeBase64ToBitmap(photoBase64) }
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = status == "CUMPLE",
                    onClick = { onStatus("CUMPLE") },
                    leadingIcon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Cumple") }
                )
                FilterChip(
                    selected = status == "NO_CUMPLE",
                    onClick = { onStatus("NO_CUMPLE") },
                    leadingIcon = { Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("No") }
                )
                OutlinedButton(onClick = onAddPhoto) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = "Subir evidencia de $title", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (bmp != null) "Foto ✓" else "Foto")
                }
            }
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Evidencia de $title",
                    modifier = Modifier.height(80.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            OutlinedTextField(value = note, onValueChange = onNote, label = { Text("Observación") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
}
