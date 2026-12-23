package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Goal
import com.example.data.GoalStatus
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.goalStatusColor

@Composable
fun MetasScreen(
    goalsState: UiState<List<Goal>>,
    isBusy: Boolean,
    onSaveGoal: (
        existingId: String?,
        title: String,
        department: String,
        targetValue: Double,
        currentValue: Double,
        unit: String,
        dueDate: String?,
        status: GoalStatus,
        notes: String?
    ) -> Unit,
    onIncrementGoal: (Goal) -> Unit,
    onCompleteGoal: (Goal) -> Unit,
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf<GoalStatus?>(null) }
    var editingGoal by remember { mutableStateOf<Goal?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Goal?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingGoal = null
                    showSheet = true
                },
                modifier = Modifier.testTag("add_goal_fab"),
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nueva meta")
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("Todas") }
                )
                GoalStatus.entries.forEach { st ->
                    FilterChip(
                        selected = selectedFilter == st,
                        onClick = { selectedFilter = if (selectedFilter == st) null else st },
                        label = { Text(st.label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            when (goalsState) {
                UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(goalsState.message)
                is UiState.Success -> {
                    val filtered = remember(goalsState.data, selectedFilter) {
                        goalsState.data.filter { selectedFilter == null || it.parsedStatus == selectedFilter }
                    }

                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            title = if (goalsState.data.isEmpty()) "Sin metas definidas" else "Sin resultados",
                            subtitle = if (goalsState.data.isEmpty())
                                "Agrega indicadores y metas operativas para dar seguimiento en tiempo real."
                            else "No hay metas en este estado.",
                            actionLabel = if (goalsState.data.isEmpty()) "Nueva meta" else null,
                            onAction = if (goalsState.data.isEmpty()) {
                                { editingGoal = null; showSheet = true }
                            } else null
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { goal ->
                                GoalCard(
                                    goal = goal,
                                    onIncrement = { onIncrementGoal(goal) },
                                    onComplete = { onCompleteGoal(goal) },
                                    onEdit = {
                                        editingGoal = goal
                                        showSheet = true
                                    },
                                    onDelete = { pendingDelete = goal }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSheet) {
        GoalEditorSheet(
            initial = editingGoal,
            isBusy = isBusy,
            onDismiss = { showSheet = false },
            onConfirm = { title, dept, target, current, unit, dueDate, status, notes ->
                onSaveGoal(editingGoal?.id, title, dept, target, current, unit, dueDate, status, notes)
                showSheet = false
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar meta") },
            text = { Text("¿Eliminar \"${target.title}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGoal(target.id)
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
private fun GoalCard(
    goal: Goal,
    onIncrement: () -> Unit,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val pct = (goal.progressFraction * 100).toInt()
    val accent = goalStatusColor(goal.parsedStatus)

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
                Text(
                    text = goal.department.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadge(text = goal.parsedStatus.label, color = accent)
            }

            Text(
                text = goal.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${trimNum(goal.currentValue)} / ${trimNum(goal.targetValue)} ${goal.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                }
                LinearProgressIndicator(
                    progress = { goal.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            if (!goal.notes.isNullOrBlank()) {
                Text(
                    text = goal.notes,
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (goal.parsedStatus != GoalStatus.COMPLETADA) {
                        FilledTonalButton(onClick = onIncrement) {
                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("+10%")
                        }
                        IconButton(onClick = onComplete) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Marcar completada",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else if (!goal.dueDate.isNullOrBlank()) {
                        Text(
                            text = "Fecha: ${goal.dueDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar meta", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Eliminar meta",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun trimNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else "%.1f".format(value)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorSheet(
    initial: Goal?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        department: String,
        targetValue: Double,
        currentValue: Double,
        unit: String,
        dueDate: String?,
        status: GoalStatus,
        notes: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var department by remember(initial) { mutableStateOf(initial?.department ?: "Operaciones") }
    var targetText by remember(initial) { mutableStateOf(initial?.targetValue?.let { trimNum(it) } ?: "100") }
    var currentText by remember(initial) { mutableStateOf(initial?.currentValue?.let { trimNum(it) } ?: "0") }
    var unit by remember(initial) { mutableStateOf(initial?.unit ?: "%") }
    var dueDate by remember(initial) { mutableStateOf(initial?.dueDate ?: "") }
    var status by remember(initial) { mutableStateOf(initial?.parsedStatus ?: GoalStatus.ACTIVA) }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var localError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initial == null) "Nueva meta operativa" else "Editar meta",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título de la meta *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_title_input")
            )
            OutlinedTextField(
                value = department,
                onValueChange = { department = it },
                label = { Text("Área / Departamento *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { currentText = it },
                    label = { Text("Actual") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Objetivo *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("%", "MXN", "Servicios", "Folios", "Unidades").forEach { u ->
                    FilterChip(
                        selected = unit == u,
                        onClick = { unit = u },
                        label = { Text(u) }
                    )
                }
            }
            OutlinedTextField(
                value = dueDate,
                onValueChange = { dueDate = it },
                label = { Text("Fecha límite (ej. 2026-12-31)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalStatus.entries.forEach { st ->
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
                label = { Text("Notas") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            if (localError != null) {
                Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        val target = targetText.toDoubleOrNull() ?: 0.0
                        val current = currentText.toDoubleOrNull() ?: 0.0
                        if (title.trim().length < 2) {
                            localError = "Ingresa un título válido."
                            return@Button
                        }
                        if (target <= 0.0) {
                            localError = "El objetivo debe ser mayor a 0."
                            return@Button
                        }
                        onConfirm(title, department, target, current.coerceAtLeast(0.0), unit, dueDate.ifBlank { null }, status, notes.ifBlank { null })
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("goal_save_button")
                ) { Text("Guardar") }
            }
        }
    }
}
