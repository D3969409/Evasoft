package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LearningCategory
import com.example.data.LearningLevel
import com.example.data.LearningModule
import com.example.data.LearningProgress

@Composable
fun LearningModuleViewerDialog(
    module: LearningModule,
    existingProgress: LearningProgress?,
    onDismiss: () -> Unit,
    onComplete: (quizScore: Int) -> Unit
) {
    val checkedSteps = remember(module.id) { mutableStateMapOf<Int, Boolean>() }
    var selectedAnswer by remember(module.id) { mutableIntStateOf(-1) }
    var quizSubmitted by remember(module.id) { mutableStateOf(false) }

    val isCorrect = selectedAnswer == module.quizCorrectIndex
    val quizScore = if (quizSubmitted && isCorrect) 100 else if (quizSubmitted) 60 else (existingProgress?.quizScore ?: 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${module.parsedCategory.label} • ${module.durationMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(text = module.title, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = module.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()
                Text("Pasos de estudio", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                module.steps.forEachIndexed { idx, step ->
                    val checked = checkedSteps[idx] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { checkedSteps[idx] = !checked }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { checkedSteps[idx] = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).padding(top = 10.dp)
                        )
                    }
                }

                if (module.keyPoints.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Puntos clave", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            module.keyPoints.forEach { kp ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(kp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                    Text("Evaluación rápida", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                }
                Text(module.quizQuestion, style = MaterialTheme.typography.bodyMedium)

                module.quizOptions.forEachIndexed { idx, opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedAnswer = idx
                                quizSubmitted = true
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedAnswer == idx,
                            onClick = {
                                selectedAnswer = idx
                                quizSubmitted = true
                            }
                        )
                        Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }

                if (quizSubmitted) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isCorrect) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isCorrect) "¡Correcto! Ya puedes marcar este módulo como completado (100%)."
                            else "Revisa la respuesta correcta: ${module.quizOptions.getOrNull(module.quizCorrectIndex).orEmpty()}",
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCorrect) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onComplete(quizScore) },
                enabled = quizSubmitted || existingProgress?.completed == true,
                modifier = Modifier.testTag("learning_complete_button")
            ) {
                Text(if (existingProgress?.completed == true) "Actualizar avance" else "Completar módulo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
fun LearningModuleEditorDialog(
    existing: LearningModule?,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.parsedCategory ?: LearningCategory.OPERACIONES) }
    var level by remember(existing) { mutableStateOf(existing?.parsedLevel ?: LearningLevel.BASICO) }
    var durationText by remember(existing) { mutableStateOf((existing?.durationMinutes ?: 10).toString()) }
    var summary by remember(existing) { mutableStateOf(existing?.summary.orEmpty()) }
    var stepsText by remember(existing) { mutableStateOf(existing?.steps?.joinToString("\n").orEmpty()) }
    var keyPointsText by remember(existing) { mutableStateOf(existing?.keyPoints?.joinToString("\n").orEmpty()) }
    var question by remember(existing) { mutableStateOf(existing?.quizQuestion.orEmpty()) }
    var optionsText by remember(existing) { mutableStateOf(existing?.quizOptions?.joinToString("\n").orEmpty()) }
    var correctIdxText by remember(existing) { mutableStateOf(((existing?.quizCorrectIndex ?: 0) + 1).toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo módulo SOP" else "Editar módulo") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("Título *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LearningCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Minutos") },
                        singleLine = true,
                        modifier = Modifier.weight(0.5f)
                    )
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(LearningLevel.entries) { lv ->
                            FilterChip(
                                selected = level == lv,
                                onClick = { level = lv },
                                label = { Text(lv.label) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it; errorMsg = null },
                    label = { Text("Resumen ejecutivo *") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it; errorMsg = null },
                    label = { Text("Pasos (uno por línea) *") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = keyPointsText,
                    onValueChange = { keyPointsText = it },
                    label = { Text("Puntos clave (uno por línea)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it; errorMsg = null },
                    label = { Text("Pregunta de evaluación *") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = optionsText,
                    onValueChange = { optionsText = it; errorMsg = null },
                    label = { Text("Opciones (una por línea, 2 a 5) *") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = correctIdxText,
                    onValueChange = { correctIdxText = it.filter(Char::isDigit) },
                    label = { Text("Número de opción correcta (1, 2, 3...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val steps = stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val keys = keyPointsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val opts = optionsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val mins = durationText.toIntOrNull()?.coerceIn(1, 300) ?: 10
                    val correctIdx = ((correctIdxText.toIntOrNull() ?: 1) - 1).coerceIn(0, (opts.size - 1).coerceAtLeast(0))
                    if (title.trim().length < 2 || summary.trim().length < 2 || steps.isEmpty() || question.trim().length < 4 || opts.size < 2) {
                        errorMsg = "Revisa título, resumen, pasos, pregunta y al menos 2 opciones."
                    } else {
                        onSave(title.trim(), category, level, mins, summary.trim(), steps, keys, question.trim(), opts, correctIdx)
                    }
                }
            ) {
                Text("Publicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
