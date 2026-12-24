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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayLesson
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LearningCategory
import com.example.data.LearningLevel
import com.example.data.LearningModule
import com.example.data.LearningProgress
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ProgressRing
import com.example.ui.components.StatusBadge

@Composable
fun AprendizajeScreen(
    currentUserUid: String,
    isSuperAdmin: Boolean,
    canDeleteModule: Boolean = isSuperAdmin,
    modulesState: UiState<List<LearningModule>>,
    progressState: UiState<List<LearningProgress>>,
    isBusy: Boolean,
    onCompleteModule: (moduleId: String, completed: Boolean, quizScore: Int) -> Unit,
    onSaveModule: (
        existingId: String?,
        title: String,
        category: LearningCategory,
        level: LearningLevel,
        durationMinutes: Int,
        summary: String,
        steps: List<String>,
        keyPoints: List<String>,
        quizQuestion: String,
        quizOptions: List<String>,
        quizCorrectIndex: Int
    ) -> Unit,
    onDeleteModule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<LearningCategory?>(null) }
    var viewingModule by remember { mutableStateOf<LearningModule?>(null) }
    var editingModule by remember { mutableStateOf<LearningModule?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showVisualRecipes by remember { mutableStateOf(true) }

    val modules = (modulesState as? UiState.Success)?.data.orEmpty()
    val allProgress = (progressState as? UiState.Success)?.data.orEmpty()
    val myProgressMap = remember(allProgress, currentUserUid) {
        allProgress.filter { it.userId == currentUserUid }.associateBy { it.moduleId }
    }
    val completedCount = modules.count { myProgressMap[it.id]?.completed == true }
    val progressFraction = if (modules.isEmpty()) 0f else completedCount.toFloat() / modules.size.toFloat()

    val filteredModules = remember(modules, selectedCategory) {
        if (selectedCategory == null) modules else modules.filter { it.parsedCategory == selectedCategory }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showVisualRecipes,
                onClick = { showVisualRecipes = true },
                label = { Text("Recetarios (5)") },
                modifier = Modifier.testTag("tab_visual_recipes")
            )
            FilterChip(
                selected = !showVisualRecipes,
                onClick = { showVisualRecipes = false },
                label = { Text("NOM-251 y Cursos") },
                modifier = Modifier.testTag("tab_nom251_courses")
            )
        }

        if (showVisualRecipes) {
            RecetariosVisualesContent(modifier = Modifier.weight(1f))
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
            // Hero Banner with Progress Ring
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_learning_banner),
                        contentDescription = "Centro de Aprendizaje Grupo Evasoft",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF071A2F).copy(alpha = 0.92f),
                                        Color(0xFF071A2F).copy(alpha = 0.3f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Centro de Aprendizaje",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "$completedCount de ${modules.size} módulos completados",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCCFBF1)
                            )
                            Text(
                                text = "Guías operativas, SOPs y evaluaciones rápidas del equipo.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Box(modifier = Modifier.padding(8.dp)) {
                                ProgressRing(
                                    progress = progressFraction,
                                    color = Color(0xFF2DD4BF),
                                    trackColor = Color.White.copy(alpha = 0.25f),
                                    size = 64.dp,
                                    strokeWidth = 7.dp,
                                    label = "${(progressFraction * 100).toInt()}%"
                                )
                            }
                        }
                    }
                }
            }

            // Category Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Todos (${modules.size})") }
                        )
                    }
                    items(LearningCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            when (modulesState) {
                UiState.Loading -> item { LoadingStateView() }
                is UiState.Error -> item { ErrorStateView(message = modulesState.message) }
                is UiState.Success -> {
                    if (filteredModules.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "Sin módulos disponibles",
                                subtitle = if (isSuperAdmin) "Crea el primer módulo de capacitación o SOP para tu equipo."
                                else "El Súper Administrador aún no publica módulos en esta categoría."
                            )
                        }
                    } else {
                        items(filteredModules, key = { it.id }) { mod ->
                            val progress = myProgressMap[mod.id]
                            val teamCompletions = allProgress.count { it.moduleId == mod.id && it.completed }
                            LearningModuleCard(
                                module = mod,
                                progress = progress,
                                isSuperAdmin = isSuperAdmin,
                                canDeleteModule = canDeleteModule,
                                teamCompletions = teamCompletions,
                                isBusy = isBusy,
                                onOpen = { viewingModule = mod },
                                onEdit = {
                                    editingModule = mod
                                    showCreateDialog = true
                                },
                                onDelete = { onDeleteModule(mod.id) }
                            )
                        }
                    }
                }
            }
        }

        if (isSuperAdmin) {
            FloatingActionButton(
                onClick = {
                    editingModule = null
                    showCreateDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("learning_add_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nuevo módulo de aprendizaje")
            }
        }
        }
    }
    }

    val openMod = viewingModule
    if (openMod != null) {
        LearningModuleViewerDialog(
            module = openMod,
            existingProgress = myProgressMap[openMod.id],
            onDismiss = { viewingModule = null },
            onComplete = { score ->
                onCompleteModule(openMod.id, true, score)
                viewingModule = null
            }
        )
    }

    if (showCreateDialog && isSuperAdmin) {
        LearningModuleEditorDialog(
            existing = editingModule,
            onDismiss = {
                showCreateDialog = false
                editingModule = null
            },
            onSave = { title, cat, level, mins, summary, steps, keyPoints, q, opts, correctIdx ->
                onSaveModule(
                    editingModule?.id,
                    title, cat, level, mins, summary, steps, keyPoints, q, opts, correctIdx
                )
                showCreateDialog = false
                editingModule = null
            }
        )
    }
}

@Composable
private fun LearningModuleCard(
    module: LearningModule,
    progress: LearningProgress?,
    isSuperAdmin: Boolean,
    canDeleteModule: Boolean,
    teamCompletions: Int,
    isBusy: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val completed = progress?.completed == true

    Card(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("learning_module_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (completed) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.MenuBook,
                            contentDescription = module.title,
                            tint = if (completed) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${module.parsedCategory.label} • ${module.parsedLevel.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    text = if (completed) "Listo ${progress?.quizScore ?: 0}%" else "Pendiente",
                    color = if (completed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                )
            }

            Text(
                text = module.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${module.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.PlayLesson, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${module.steps.size} pasos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isSuperAdmin && teamCompletions > 0) {
                        Text(
                            text = "• $teamCompletions comp.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (isSuperAdmin) {
                    Row {
                        IconButton(onClick = onEdit, enabled = !isBusy) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar módulo", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (canDeleteModule) {
                            IconButton(onClick = onDelete, enabled = !isBusy) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar módulo", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}
