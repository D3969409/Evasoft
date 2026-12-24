package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Employee
import com.example.data.FormRecord
import com.example.data.FormStatus
import com.example.data.FormTemplateType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FormatEditorDialog(
    template: FormTemplateType,
    existingRecord: FormRecord?,
    defaultPreparedBy: String,
    employees: List<Employee>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        department: String,
        preparedBy: String,
        recordDate: String,
        status: FormStatus,
        fields: Map<String, String>,
        checklistStates: Map<String, Boolean>,
        observations: String?,
        signatureConfirmed: Boolean
    ) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember(existingRecord, template) {
        mutableStateOf(existingRecord?.title ?: template.label)
    }
    var department by remember(existingRecord) {
        mutableStateOf(existingRecord?.department ?: "Operaciones")
    }
    var preparedBy by remember(existingRecord, defaultPreparedBy) {
        mutableStateOf(existingRecord?.preparedBy ?: defaultPreparedBy)
    }
    var recordDate by remember(existingRecord) {
        mutableStateOf(existingRecord?.recordDate ?: today)
    }
    var status by remember(existingRecord) {
        mutableStateOf(existingRecord?.parsedStatus ?: FormStatus.ENVIADO)
    }
    var observations by remember(existingRecord) {
        mutableStateOf(existingRecord?.observations.orEmpty())
    }
    var signatureConfirmed by remember(existingRecord) {
        mutableStateOf(existingRecord?.signatureConfirmed ?: false)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val fieldValues = remember(existingRecord, template) {
        mutableStateMapOf<String, String>().apply {
            template.fieldSpecs.forEach { spec ->
                put(spec.key, existingRecord?.fields?.get(spec.key).orEmpty())
            }
        }
    }
    val checklistMap = remember(existingRecord, template) {
        mutableStateMapOf<String, Boolean>().apply {
            template.defaultChecklistItems.forEach { item ->
                put(item, existingRecord?.checklistStates?.get(item) ?: false)
            }
        }
    }
    val departments = remember(employees) {
        (listOf("Operaciones", "Administración", "Soporte TI", "Compras", "Dirección General") +
            employees.map { it.department }.filter { it.isNotBlank() }).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (existingRecord == null) "Nuevo: ${template.shortLabel}" else "Editar ${existingRecord.folioCode}",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = template.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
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
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Título o asunto *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("form_title_input")
                )
                OutlinedTextField(
                    value = preparedBy,
                    onValueChange = { preparedBy = it; validationError = null },
                    label = { Text("Elaborado por *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        label = { Text("Área *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = recordDate,
                        onValueChange = { recordDate = it },
                        label = { Text("Fecha") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(departments) { dept ->
                        FilterChip(
                            selected = department == dept,
                            onClick = { department = dept },
                            label = { Text(dept) }
                        )
                    }
                }

                Text("Estado", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FormStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Campos del formato", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                template.fieldSpecs.forEach { spec ->
                    OutlinedTextField(
                        value = fieldValues[spec.key].orEmpty(),
                        onValueChange = { fieldValues[spec.key] = it },
                        label = { Text(spec.label) },
                        placeholder = { Text(spec.placeholder) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Lista de verificación", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                template.defaultChecklistItems.forEach { item ->
                    val checked = checklistMap[item] == true
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { checklistMap[item] = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = observations,
                    onValueChange = { observations = it },
                    label = { Text("Observaciones / notas") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Confirmar firma digital", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Avalo que la información registrada es correcta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = signatureConfirmed,
                        onCheckedChange = { signatureConfirmed = it }
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length < 2 || department.trim().isEmpty() || preparedBy.trim().length < 2) {
                        validationError = "Completa título, área y nombre del responsable."
                    } else {
                        onSave(
                            title.trim(),
                            department.trim(),
                            preparedBy.trim(),
                            recordDate.trim().ifEmpty { today },
                            status,
                            fieldValues.toMap(),
                            checklistMap.toMap(),
                            observations.trim().ifEmpty { null },
                            signatureConfirmed
                        )
                    }
                },
                modifier = Modifier.testTag("form_save_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
