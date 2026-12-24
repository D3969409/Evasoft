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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccessLevel
import com.example.data.ActiveMemberSession
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.BusinessUnit
import com.example.data.DefaultOrgCatalog
import com.example.data.Employee
import com.example.data.FinanceEngine
import com.example.data.JobPosition
import com.example.data.StaffCredit
import com.example.data.StaffCreditType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMxn

@Composable
fun PersonalNominaScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    employees: List<Employee>,
    attendanceRecords: List<AttendanceRecord>,
    staffCredits: List<StaffCredit>,
    onSaveAttendance: (AttendanceRecord) -> Unit,
    onSaveCredit: (StaffCredit) -> Unit,
    modifier: Modifier = Modifier
) {
    val canSeePayrollAndCredits = session.accessLevel.canAccess(AccessLevel.GERENCIA)
    var tab by remember { mutableIntStateOf(0) } // 0 = Asistencia / Pre-nómina, 1 = Créditos y consumos
    var showAttendanceSheet by remember { mutableStateOf(false) }
    var showCreditSheet by remember { mutableStateOf(false) }

    val defaultUnitId = if (session.unitId == DefaultOrgCatalog.ALL_UNITS_ID) "dk_box" else session.unitId
    val totalPayroll = attendanceRecords.sumOf { it.netDayPay }
    val pendingCredits = staffCredits.filter { !it.settled }.sumOf {
        if (it.parsedType == StaffCreditType.ABONO) -it.amount else it.amount
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (tab == 0) showAttendanceSheet = true else showCreditSheet = true },
                modifier = Modifier.testTag("add_attendance_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = if (tab == 0) "Registrar asistencia" else "Registrar consumo/crédito")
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
            if (canSeePayrollAndCredits) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = tab == 0, onClick = { tab = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2), label = { Text("Pre-nómina") })
                    SegmentedButton(selected = tab == 1, onClick = { tab = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2), label = { Text("Créditos") })
                }
                Spacer(Modifier.height(10.dp))
            }

            if (tab == 0) {
                if (canSeePayrollAndCredits) {
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Pre-nómina acumulada", style = MaterialTheme.typography.titleSmall)
                            Text(formatMxn(totalPayroll), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (attendanceRecords.isEmpty()) {
                    EmptyStateView(
                        title = "Sin registros de asistencia",
                        subtitle = "Pasa lista del personal dado de alta por Dirección.",
                        actionLabel = "Registrar asistencia",
                        onAction = { showAttendanceSheet = true }
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(attendanceRecords, key = { it.id }) { r ->
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.employeeName, style = MaterialTheme.typography.titleSmall)
                                        Text("${r.parsedPosition.label} • ${DefaultOrgCatalog.shortUnitName(r.unitId)} • ${r.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        StatusBadge(
                                            r.parsedStatus.label,
                                            when (r.parsedStatus) {
                                                AttendanceStatus.PRESENTE -> MaterialTheme.colorScheme.secondary
                                                AttendanceStatus.RETARDO -> MaterialTheme.colorScheme.tertiary
                                                AttendanceStatus.FALTA -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        if (canSeePayrollAndCredits) {
                                            Text(formatMxn(r.netDayPay), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f))) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Saldo pendiente créditos/consumos", style = MaterialTheme.typography.titleSmall)
                        Text(formatMxn(pendingCredits), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (staffCredits.isEmpty()) {
                    EmptyStateView(
                        title = "Sin créditos ni consumos",
                        subtitle = "Registra préstamos, abonos y consumos de alimentos del personal.",
                        actionLabel = "Registrar movimiento",
                        onAction = { showCreditSheet = true }
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(staffCredits, key = { it.id }) { cr ->
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${cr.employeeName} — ${cr.concept}", style = MaterialTheme.typography.titleSmall)
                                        Text("${cr.parsedType.label} • ${cr.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(formatMxn(cr.amount), fontWeight = FontWeight.Bold, color = if (cr.parsedType == StaffCreditType.ABONO) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAttendanceSheet) {
        AttendanceSheet(
            canSeeWage = canSeePayrollAndCredits,
            canPickUnit = canSeePayrollAndCredits,
            defaultUnitId = defaultUnitId,
            units = units,
            employees = employees,
            onDismiss = { showAttendanceSheet = false },
            onSave = { onSaveAttendance(it); showAttendanceSheet = false }
        )
    }

    if (showCreditSheet && canSeePayrollAndCredits) {
        StaffCreditSheet(
            units = units,
            employees = employees,
            onDismiss = { showCreditSheet = false },
            onSave = { onSaveCredit(it); showCreditSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttendanceSheet(
    canSeeWage: Boolean,
    canPickUnit: Boolean,
    defaultUnitId: String,
    units: List<BusinessUnit>,
    employees: List<Employee>,
    onDismiss: () -> Unit,
    onSave: (AttendanceRecord) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var unitId by remember { mutableStateOf(defaultUnitId) }
    var date by remember { mutableStateOf(FinanceEngine.todayStr()) }
    var selectedEmp by remember { mutableStateOf(employees.firstOrNull()) }
    var manualName by remember { mutableStateOf(employees.firstOrNull()?.fullName ?: "") }
    var position by remember { mutableStateOf(selectedEmp?.parsedJobPosition ?: JobPosition.COCINERO) }
    var status by remember { mutableStateOf(AttendanceStatus.PRESENTE) }
    var wage by remember { mutableStateOf("320") }
    var extra by remember { mutableStateOf("0") }
    var ded by remember { mutableStateOf("0") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (canSeeWage) "Asistencia y Pre-nómina" else "Pase de Lista", style = MaterialTheme.typography.headlineSmall)
            if (canPickUnit) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    units.forEach { u -> FilterChip(selected = unitId == u.id, onClick = { unitId = u.id }, label = { Text(u.shortName) }) }
                }
            }
            if (employees.isNotEmpty()) {
                Text("Selecciona empleado registrado:", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    employees.forEach { emp ->
                        FilterChip(
                            selected = selectedEmp?.id == emp.id,
                            onClick = { selectedEmp = emp; manualName = emp.fullName; position = emp.parsedJobPosition },
                            label = { Text(emp.fullName.substringBefore(" ")) }
                        )
                    }
                }
            }
            OutlinedTextField(value = manualName, onValueChange = { manualName = it }, label = { Text("Nombre del empleado *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AttendanceStatus.entries.forEach { st -> FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) }) }
            }
            OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (canSeeWage) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = wage, onValueChange = { wage = it }, label = { Text("Sueldo día") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = extra, onValueChange = { extra = it }, label = { Text("Extra") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ded, onValueChange = { ded = it }, label = { Text("Desc.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(onClick = {
                    if (manualName.isNotBlank()) {
                        onSave(
                            AttendanceRecord(
                                unitId = unitId,
                                date = date.trim().ifBlank { FinanceEngine.todayStr() },
                                employeeId = selectedEmp?.id ?: "manual",
                                employeeName = manualName.trim(),
                                jobPosition = position.name,
                                status = status.name,
                                dailyWage = if (canSeeWage) (wage.toDoubleOrNull() ?: 0.0) else 0.0,
                                extraPay = if (canSeeWage) (extra.toDoubleOrNull() ?: 0.0) else 0.0,
                                deduction = if (canSeeWage) (ded.toDoubleOrNull() ?: 0.0) else 0.0
                            )
                        )
                    }
                }, modifier = Modifier.weight(1f)) { Text("Guardar") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StaffCreditSheet(
    units: List<BusinessUnit>,
    employees: List<Employee>,
    onDismiss: () -> Unit,
    onSave: (StaffCredit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var unitId by remember { mutableStateOf(units.firstOrNull()?.id ?: "dk_box") }
    var empName by remember { mutableStateOf(employees.firstOrNull()?.fullName ?: "") }
    var type by remember { mutableStateOf(StaffCreditType.CONSUMO) }
    var concept by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Crédito o Consumo de Personal", style = MaterialTheme.typography.headlineSmall)
            if (employees.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    employees.forEach { emp -> FilterChip(selected = empName == emp.fullName, onClick = { empName = emp.fullName }, label = { Text(emp.fullName.substringBefore(" ")) }) }
                }
            }
            OutlinedTextField(value = empName, onValueChange = { empName = it }, label = { Text("Empleado *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StaffCreditType.entries.forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) }) }
            }
            OutlinedTextField(value = concept, onValueChange = { concept = it }, label = { Text("Concepto *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Monto (MXN) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (empName.isNotBlank() && concept.isNotBlank() && amt > 0.0) {
                        onSave(
                            StaffCredit(
                                unitId = unitId,
                                date = FinanceEngine.todayStr(),
                                employeeName = empName.trim(),
                                type = type.name,
                                concept = concept.trim(),
                                amount = amt
                            )
                        )
                    }
                }, modifier = Modifier.weight(1f)) { Text("Guardar") }
            }
        }
    }
}
