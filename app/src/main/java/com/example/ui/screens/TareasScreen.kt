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
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import com.example.data.AccessLevel
import com.example.data.ActiveMemberSession
import com.example.data.BusinessUnit
import com.example.data.DefaultOrgCatalog
import com.example.data.Employee
import com.example.data.FinanceEngine
import com.example.data.WorkTask
import com.example.data.WorkTaskStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.util.ImageCompressor
import kotlinx.coroutines.launch

@Composable
fun TareasScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    employees: List<Employee>,
    tasks: List<WorkTask>,
    onSaveTask: (WorkTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var transferTarget by remember { mutableStateOf<WorkTask?>(null) }
    var completeTarget by remember { mutableStateOf<WorkTask?>(null) }

    val canDelete = session.accessLevel.canAccess(AccessLevel.GERENCIA)
    val defaultUnitId = if (session.unitId == DefaultOrgCatalog.ALL_UNITS_ID) "dk_box" else session.unitId

    // Role-scoped candidate assignees (Dirección/Gerencia -> everyone; Jefatura/Cocina -> employees in their unit)
    val assignablePeople = remember(employees, session) {
        val scoped = if (session.accessLevel.canAccess(AccessLevel.GERENCIA)) employees
        else employees.filter { it.effectiveUnitId == session.unitId }
        scoped.map { it.fullName }.ifEmpty { employees.map { it.fullName } }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Asignar nueva tarea")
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
                text = "Asigna, traspasa entre compañeros y completa con evidencia fotográfica.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            if (tasks.isEmpty()) {
                EmptyStateView(
                    title = "Sin tareas asignadas",
                    subtitle = "Crea la primera tarea operativa y elige quién la ejecutará.",
                    actionLabel = "Asignar tarea",
                    onAction = { showCreate = true }
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(tasks, key = { it.id }) { task ->
                        val bmp = remember(task.evidencePhotoBase64) { ImageCompressor.decodeBase64ToBitmap(task.evidencePhotoBase64) }
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(task.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusBadge(
                                        task.parsedStatus.label,
                                        when (task.parsedStatus) {
                                            WorkTaskStatus.PENDIENTE -> MaterialTheme.colorScheme.tertiary
                                            WorkTaskStatus.EN_PROCESO -> MaterialTheme.colorScheme.primary
                                            WorkTaskStatus.TRASPASADA -> MaterialTheme.colorScheme.error
                                            WorkTaskStatus.COMPLETADA -> MaterialTheme.colorScheme.secondary
                                        }
                                    )
                                }
                                if (task.description.isNotBlank()) Text(task.description, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "${DefaultOrgCatalog.shortUnitName(task.unitId)} • Para: ${task.assignedTo} • Por: ${task.assignedBy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (task.transferHistory.isNotEmpty()) {
                                    Text(
                                        text = "Traspasos: ${task.transferHistory.last()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Evidencia de ${task.title}",
                                        modifier = Modifier.height(100.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (task.parsedStatus != WorkTaskStatus.COMPLETADA) {
                                            OutlinedButton(onClick = { transferTarget = task }) {
                                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Traspasar tarea", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("Traspasar")
                                            }
                                            Button(onClick = { completeTarget = task }) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Completar tarea", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("Listo")
                                            }
                                        }
                                    }
                                    if (canDelete) {
                                        IconButton(onClick = { onDeleteTask(task.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar tarea", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateTaskSheet(
            canPickUnit = session.accessLevel.canAccess(AccessLevel.GERENCIA),
            defaultUnitId = defaultUnitId,
            assignedBy = session.displayName,
            units = units,
            assignablePeople = assignablePeople,
            onDismiss = { showCreate = false },
            onSave = { onSaveTask(it); showCreate = false }
        )
    }

    transferTarget?.let { target ->
        TransferTaskDialog(
            task = target,
            currentActor = session.displayName,
            assignablePeople = assignablePeople,
            onDismiss = { transferTarget = null },
            onConfirm = { newOwner ->
                val historyEntry = "${target.assignedTo} → $newOwner (por ${session.displayName})"
                onSaveTask(
                    target.copy(
                        assignedTo = newOwner,
                        status = WorkTaskStatus.TRASPASADA.name,
                        transferHistory = target.transferHistory + historyEntry
                    )
                )
                transferTarget = null
            }
        )
    }

    completeTarget?.let { target ->
        CompleteTaskDialog(
            task = target,
            onDismiss = { completeTarget = null },
            onConfirm = { note, photo ->
                onSaveTask(
                    target.copy(
                        status = WorkTaskStatus.COMPLETADA.name,
                        completionNote = note.ifBlank { null },
                        evidencePhotoBase64 = photo ?: target.evidencePhotoBase64
                    )
                )
                completeTarget = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateTaskSheet(
    canPickUnit: Boolean,
    defaultUnitId: String,
    assignedBy: String,
    units: List<BusinessUnit>,
    assignablePeople: List<String>,
    onDismiss: () -> Unit,
    onSave: (WorkTask) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var unitId by remember { mutableStateOf(defaultUnitId) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var assignedTo by remember { mutableStateOf(assignablePeople.firstOrNull() ?: "") }
    var priority by remember { mutableStateOf("MEDIA") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Asignar tarea", style = MaterialTheme.typography.headlineSmall)
            if (canPickUnit) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    units.forEach { u -> FilterChip(selected = unitId == u.id, onClick = { unitId = u.id }, label = { Text(u.shortName) }) }
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Actividad * (ej. Limpiar freidora)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Instrucciones") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            if (assignablePeople.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    assignablePeople.forEach { p -> FilterChip(selected = assignedTo == p, onClick = { assignedTo = p }, label = { Text(p.substringBefore(" ")) }) }
                }
            }
            OutlinedTextField(value = assignedTo, onValueChange = { assignedTo = it }, label = { Text("Asignar a *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALTA", "MEDIA", "BAJA").forEach { pr -> FilterChip(selected = priority == pr, onClick = { priority = pr }, label = { Text(pr) }) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(onClick = {
                    if (title.isNotBlank() && assignedTo.isNotBlank()) {
                        onSave(
                            WorkTask(
                                unitId = unitId,
                                title = title.trim(),
                                description = desc.trim(),
                                assignedBy = assignedBy,
                                assignedTo = assignedTo.trim(),
                                dueDate = FinanceEngine.todayStr(),
                                priority = priority,
                                status = WorkTaskStatus.PENDIENTE.name
                            )
                        )
                    }
                }, modifier = Modifier.weight(1f).testTag("save_task_button")) { Text("Asignar") }
            }
        }
    }
}

@Composable
private fun TransferTaskDialog(
    task: WorkTask,
    currentActor: String,
    assignablePeople: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var targetName by remember { mutableStateOf(assignablePeople.firstOrNull { it != task.assignedTo } ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Traspasar: ${task.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Actualmente asignada a: ${task.assignedTo}", style = MaterialTheme.typography.bodySmall)
                if (assignablePeople.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        assignablePeople.forEach { p -> FilterChip(selected = targetName == p, onClick = { targetName = p }, label = { Text(p.substringBefore(" ")) }) }
                    }
                }
                OutlinedTextField(value = targetName, onValueChange = { targetName = it }, label = { Text("Nuevo responsable *") }, singleLine = true)
            }
        },
        confirmButton = { Button(onClick = { if (targetName.isNotBlank()) onConfirm(targetName.trim()) }) { Text("Traspasar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun CompleteTaskDialog(
    task: WorkTask,
    onDismiss: () -> Unit,
    onConfirm: (String, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                ImageCompressor.compressUriToBase64(context, uri).onSuccess { photo = it }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Completar tarea") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Notas de cierre") }, maxLines = 2)
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = "Adjuntar evidencia", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (photo != null) "Evidencia lista ✓" else "Adjuntar foto evidencia")
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(note, photo) }) { Text("Marcar completa") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
