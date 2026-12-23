package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Employee
import com.example.data.Folio
import com.example.data.FolioStatus
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.folioStatusColor
import com.example.ui.components.formatMxn
import com.example.util.ImageCompressor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoliosScreen(
    foliosState: UiState<List<Folio>>,
    employees: List<Employee>,
    isBusy: Boolean,
    onSaveFolio: (
        existingId: String?,
        folioNumber: String?,
        title: String,
        category: String,
        assignedTo: String?,
        amount: Double,
        status: FolioStatus,
        notes: String?,
        photoBase64: String?
    ) -> Unit,
    onUpdateStatus: (String, FolioStatus) -> Unit,
    onDeleteFolio: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<FolioStatus?>(null) }
    var editingFolio by remember { mutableStateOf<Folio?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Folio?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingFolio = null
                    showSheet = true
                },
                modifier = Modifier.testTag("add_folio_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nuevo folio")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("folios_search_input"),
                placeholder = { Text("Buscar por folio, concepto o área...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("Todos") }
                )
                FolioStatus.entries.forEach { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = { selectedStatus = if (selectedStatus == st) null else st },
                        label = { Text(st.label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            when (foliosState) {
                UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(foliosState.message)
                is UiState.Success -> {
                    val filtered = remember(foliosState.data, searchQuery, selectedStatus) {
                        val q = searchQuery.trim().lowercase()
                        foliosState.data.filter { f ->
                            val statusOk = selectedStatus == null || f.parsedStatus == selectedStatus
                            val searchOk = q.isEmpty() ||
                                f.folioNumber.lowercase().contains(q) ||
                                f.title.lowercase().contains(q) ||
                                f.category.lowercase().contains(q) ||
                                (f.assignedTo ?: "").lowercase().contains(q)
                            statusOk && searchOk
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            title = if (foliosState.data.isEmpty()) "Sin folios registrados" else "Sin resultados",
                            subtitle = if (foliosState.data.isEmpty())
                                "Presiona + para crear tu primer folio operativo con foto comprimida."
                            else "Prueba otro término de búsqueda o filtro de estado.",
                            actionLabel = if (foliosState.data.isEmpty()) "Nuevo folio" else null,
                            onAction = if (foliosState.data.isEmpty()) {
                                { editingFolio = null; showSheet = true }
                            } else null
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { folio ->
                                FolioCard(
                                    folio = folio,
                                    onEdit = {
                                        editingFolio = folio
                                        showSheet = true
                                    },
                                    onDelete = { pendingDelete = folio },
                                    onStatusChange = { newStatus ->
                                        onUpdateStatus(folio.id, newStatus)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSheet) {
        FolioEditorSheet(
            initial = editingFolio,
            employees = employees,
            isBusy = isBusy,
            onDismiss = { showSheet = false },
            onConfirm = { folioNumber, title, category, assignedTo, amount, status, notes, photoBase64 ->
                onSaveFolio(
                    editingFolio?.id,
                    folioNumber,
                    title,
                    category,
                    assignedTo,
                    amount,
                    status,
                    notes,
                    photoBase64
                )
                showSheet = false
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar folio") },
            text = { Text("¿Deseas eliminar ${target.folioNumber} — ${target.title}?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFolio(target.id)
                        pendingDelete = null
                    }
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun FolioCard(
    folio: Folio,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (FolioStatus) -> Unit
) {
    val thumbBitmap = remember(folio.photoBase64) {
        ImageCompressor.decodeBase64ToBitmap(folio.photoBase64)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = folio.folioNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (thumbBitmap != null) {
                        Icon(
                            imageVector = Icons.Rounded.Photo,
                            contentDescription = "Tiene foto adjunta",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                StatusBadge(
                    text = folio.parsedStatus.label,
                    color = folioStatusColor(folio.parsedStatus)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap.asImageBitmap(),
                        contentDescription = "Evidencia de ${folio.folioNumber}",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = folio.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${folio.category}  •  ${folio.assignedTo ?: "Sin asignar"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatMxn(folio.amount),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (!folio.notes.isNullOrBlank()) {
                Text(
                    text = folio.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FolioStatus.entries.forEach { st ->
                        if (st != folio.parsedStatus) {
                            FilterChip(
                                selected = false,
                                onClick = { onStatusChange(st) },
                                label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar folio",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Eliminar folio",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolioEditorSheet(
    initial: Folio?,
    employees: List<Employee>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        folioNumber: String?,
        title: String,
        category: String,
        assignedTo: String?,
        amount: Double,
        status: FolioStatus,
        notes: String?,
        photoBase64: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var folioNumber by remember(initial) { mutableStateOf(initial?.folioNumber ?: "") }
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "Operaciones") }
    var assignedTo by remember(initial) { mutableStateOf(initial?.assignedTo ?: "") }
    var amountText by remember(initial) { mutableStateOf(initial?.amount?.toString() ?: "") }
    var status by remember(initial) { mutableStateOf(initial?.parsedStatus ?: FolioStatus.PENDIENTE) }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var photoBase64 by remember(initial) { mutableStateOf(initial?.photoBase64) }
    var compressingPhoto by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val previewBitmap = remember(photoBase64) {
        ImageCompressor.decodeBase64ToBitmap(photoBase64)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            compressingPhoto = true
            localError = null
            scope.launch {
                ImageCompressor.compressUriToBase64(context, uri)
                    .onSuccess { b64 -> photoBase64 = b64 }
                    .onFailure { localError = it.localizedMessage ?: "No se pudo comprimir la foto." }
                compressingPhoto = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Nuevo folio operativo" else "Editar ${initial.folioNumber}",
                style = MaterialTheme.typography.headlineSmall
            )

            if (initial == null) {
                OutlinedTextField(
                    value = folioNumber,
                    onValueChange = { folioNumber = it },
                    label = { Text("Número de folio (opcional, auto)") },
                    placeholder = { Text("EV-2026-0001") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Concepto *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("folio_title_input")
            )

            Text("Categoría", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Operaciones", "Administración", "Compras", "Soporte", "Logística").forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Monto (MXN)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = assignedTo,
                onValueChange = { assignedTo = it },
                label = { Text("Responsable") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (employees.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    employees.filter { it.active }.take(6).forEach { emp ->
                        FilterChip(
                            selected = assignedTo == emp.fullName,
                            onClick = { assignedTo = emp.fullName },
                            label = { Text(emp.fullName.substringBefore(" ")) }
                        )
                    }
                }
            }

            Text("Estado", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FolioStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Observaciones") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            // Compressed photo evidence picker (Zero storage permission Photo Picker)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Evidencia fotográfica (compresión automática)", style = MaterialTheme.typography.labelMedium)
                if (previewBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Foto comprimida",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { photoBase64 = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Quitar foto")
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !compressingPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folio_pick_photo_button")
                ) {
                    if (compressingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Comprimiendo imagen...")
                    } else {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (previewBitmap == null) "Adjuntar foto" else "Cambiar foto")
                    }
                }
            }

            if (localError != null) {
                Text(
                    text = localError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancelar") }
                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        val amount = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
                        if (cleanTitle.length < 2) {
                            localError = "Ingresa un concepto de al menos 2 caracteres."
                            return@Button
                        }
                        if (amount < 0.0) {
                            localError = "El monto no puede ser negativo."
                            return@Button
                        }
                        onConfirm(
                            folioNumber.ifBlank { null },
                            cleanTitle,
                            category,
                            assignedTo.ifBlank { null },
                            amount,
                            status,
                            notes.ifBlank { null },
                            photoBase64
                        )
                    },
                    enabled = !isBusy && !compressingPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("folio_save_button")
                ) { Text("Guardar") }
            }
        }
    }
}
