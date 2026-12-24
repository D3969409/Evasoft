package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceRecord
import com.example.data.BusinessUnit
import com.example.data.CedisOrder
import com.example.data.DailyValuesCut
import com.example.data.DefaultOrgCatalog
import com.example.data.FinanceEngine
import com.example.data.PeriodFinancialSummary
import com.example.data.ReportPeriod
import com.example.data.UnitOperatingCost
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMxn

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DireccionReportsScreen(
    isDireccion: Boolean,
    units: List<BusinessUnit>,
    dailyCuts: List<DailyValuesCut>,
    cedisOrders: List<CedisOrder>,
    operatingCosts: List<UnitOperatingCost>,
    attendanceRecords: List<AttendanceRecord>,
    isBusy: Boolean,
    onSaveOperatingCost: (UnitOperatingCost) -> Unit,
    onUpdateUnit: (BusinessUnit) -> Unit,
    onExportPdf: (PeriodFinancialSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.SEMANAL) }
    var selectedUnitId by remember { mutableStateOf(DefaultOrgCatalog.ALL_UNITS_ID) }
    var showCostDialog by remember { mutableStateOf(false) }
    var showStoreDialog by remember { mutableStateOf(false) }

    val summary = remember(selectedPeriod, selectedUnitId, units, dailyCuts, cedisOrders, operatingCosts, attendanceRecords) {
        FinanceEngine.calculate(
            period = selectedPeriod,
            selectedUnitId = selectedUnitId,
            units = units,
            dailyCuts = dailyCuts,
            cedisOrders = cedisOrders,
            operatingCosts = operatingCosts,
            attendanceRecords = attendanceRecords
        )
    }

    val selectedUnit = units.firstOrNull { it.id == selectedUnitId }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Period Toggle
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ReportPeriod.entries.forEachIndexed { idx, period ->
                    SegmentedButton(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        shape = SegmentedButtonDefaults.itemShape(idx, ReportPeriod.entries.size),
                        label = { Text(period.label) }
                    )
                }
            }
        }

        // Unit Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedUnitId == DefaultOrgCatalog.ALL_UNITS_ID,
                    onClick = { selectedUnitId = DefaultOrgCatalog.ALL_UNITS_ID },
                    label = { Text("Todas (Grupo)") }
                )
                units.forEach { u ->
                    FilterChip(
                        selected = selectedUnitId == u.id,
                        onClick = { selectedUnitId = u.id },
                        label = { Text(u.shortName) }
                    )
                }
            }
        }

        // Actions Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onExportPdf(summary) },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f).testTag("export_pnl_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Exportar PDF")
                }
                if (isDireccion && selectedUnit != null) {
                    Button(
                        onClick = { showCostDialog = true },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f).testTag("add_real_cost_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Costos reales")
                    }
                }
            }
        }

        // Headline Financial Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(summary.unitLabel, style = MaterialTheme.typography.titleMedium)
                        StatusBadge(
                            text = "${"%.1f".format(summary.salesGoalAttainmentPct)}% meta",
                            color = if (summary.salesGoalAttainmentPct >= 100.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(formatMxn(summary.grossSales), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Venta bruta ${selectedPeriod.label.lowercase()} • Meta: ${formatMxn(summary.salesGoal)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    ReportRow("Voucher digital (Uber/DiDi/Rappi)", formatMxn(summary.digitalVoucherSales))
                    ReportRow("Efectivo recibido (DiDi Ef. + Física)", formatMxn(summary.cashReceived), bold = true)
                    ReportRow("Impuesto apps (solo Uber/Rappi/DiDi)", formatMxn(summary.appTaxPayable))
                }
            }
        }

        // Sales by Channel
        item {
            SectionHeader(title = "Ventas por canal")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    summary.salesByChannel.forEach { (ch, amt) ->
                        ReportRow(ch.label, formatMxn(amt))
                    }
                }
            }
        }

        // Sales by Store / Brand
        if (summary.salesByStore.isNotEmpty()) {
            item {
                SectionHeader(title = "Ventas por tienda / marca")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        summary.salesByStore.entries.sortedByDescending { it.value }.forEach { (store, amt) ->
                            ReportRow(store, formatMxn(amt))
                        }
                    }
                }
            }
        }

        // Estado de Resultados (P&L)
        item {
            SectionHeader(title = "Estado de Resultados (${selectedPeriod.label})")
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportRow("(+) Venta bruta", formatMxn(summary.grossSales), bold = true)
                    ReportRow("(-) Impuesto apps (Uber/Rappi/DiDi)", formatMxn(summary.appTaxPayable))
                    ReportRow("(-) Compras diarias sucursal", formatMxn(summary.dailyPurchasesCost))
                    ReportRow("(-) Pedidos a CEDIS", formatMxn(summary.cedisCost))
                    ReportRow(
                        "(=) Costo de producción (${"%.1f".format(summary.productionCostPct)}% vs ${"%.0f".format(summary.targetProdCostPct)}%)",
                        formatMxn(summary.totalProductionCost),
                        bold = true
                    )
                    ReportRow("(-) Servicios reales", formatMxn(summary.servicesCost))
                    ReportRow("(-) Renta real (meta ${"%.1f".format(summary.targetRentPct)}%)", formatMxn(summary.rentCost))
                    ReportRow("(-) Indirectos (meta ${"%.1f".format(summary.targetIndirectPct)}%)", formatMxn(summary.indirectCost))
                    ReportRow("(-) Nómina (meta ${"%.1f".format(summary.targetPayrollPct)}%)", formatMxn(summary.payrollCost))
                    ReportRow("(-) Comida personal (meta ${"%.1f".format(summary.targetStaffFoodPct)}%)", formatMxn(summary.staffFoodCost))
                    HorizontalDivider()
                    ReportRow(
                        "Utilidad operativa estimada",
                        formatMxn(summary.estimatedOperatingProfit),
                        bold = true,
                        highlight = true
                    )
                }
            }
        }

        // Quality & Ratings KPIs
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(
                            text = if (summary.avgAppRating > 0) "${"%.2f".format(summary.avgAppRating)} ★ (meta > 4.6)" else "Sin calificaciones aún",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    StatusBadge(
                        text = "${summary.totalComplaints} / ${summary.maxComplaintsGoal} reclamos",
                        color = if (summary.totalComplaints <= summary.maxComplaintsGoal) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Store / Brand Manager per Unit (Dirección only)
        if (isDireccion && selectedUnit != null) {
            item {
                SectionHeader(
                    title = "Marcas / tiendas de ${selectedUnit.shortName}",
                    actionLabel = "Agregar",
                    onAction = { showStoreDialog = true }
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    FlowRow(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectedUnit.stores.forEach { store ->
                            InputChip(
                                selected = true,
                                onClick = {},
                                leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(store) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Quitar $store",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                    TextButton(
                        onClick = { showStoreDialog = true },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Administrar marcas de la unidad")
                    }
                }
            }
        }
    }

    if (showCostDialog && selectedUnit != null) {
        RealOperatingCostDialog(
            unit = selectedUnit,
            onDismiss = { showCostDialog = false },
            onSave = { cost ->
                onSaveOperatingCost(cost)
                showCostDialog = false
            }
        )
    }

    if (showStoreDialog && selectedUnit != null) {
        UnitStoresManagerDialog(
            unit = selectedUnit,
            onDismiss = { showStoreDialog = false },
            onSave = { updatedStores ->
                onUpdateUnit(selectedUnit.copy(stores = updatedStores))
                showStoreDialog = false
            }
        )
    }
}

@Composable
private fun ReportRow(label: String, value: String, bold: Boolean = false, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RealOperatingCostDialog(
    unit: BusinessUnit,
    onDismiss: () -> Unit,
    onSave: (UnitOperatingCost) -> Unit
) {
    var date by remember { mutableStateOf(FinanceEngine.todayStr()) }
    var services by remember { mutableStateOf("") }
    var rent by remember { mutableStateOf("") }
    var indirect by remember { mutableStateOf("") }
    var payroll by remember { mutableStateOf("") }
    var staffFood by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Costos reales — ${unit.shortName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(value = services, onValueChange = { services = it }, label = { Text("Servicios reales (luz/agua/gas/internet)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = rent, onValueChange = { rent = it }, label = { Text("Renta real (MXN)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = indirect, onValueChange = { indirect = it }, label = { Text("Costos indirectos (MXN)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = payroll, onValueChange = { payroll = it }, label = { Text("Nómina real (opcional, MXN)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = staffFood, onValueChange = { staffFood = it }, label = { Text("Comida de personal (MXN)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas") }, maxLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    UnitOperatingCost(
                        unitId = unit.id,
                        date = date.trim().ifBlank { FinanceEngine.todayStr() },
                        servicesCost = services.toDoubleOrNull() ?: 0.0,
                        rentCost = rent.toDoubleOrNull() ?: 0.0,
                        indirectCost = indirect.toDoubleOrNull() ?: 0.0,
                        payrollCost = payroll.toDoubleOrNull() ?: 0.0,
                        staffFoodCost = staffFood.toDoubleOrNull() ?: 0.0,
                        notes = notes.ifBlank { null }
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitStoresManagerDialog(
    unit: BusinessUnit,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var stores by remember { mutableStateOf(unit.stores) }
    var newStore by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Marcas de ${unit.shortName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newStore,
                        onValueChange = { newStore = it },
                        label = { Text("Nueva marca") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = newStore.trim()
                            if (clean.isNotEmpty() && clean !in stores) {
                                stores = stores + clean
                                newStore = ""
                            }
                        }
                    ) { Text("+") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    stores.forEach { st ->
                        InputChip(
                            selected = true,
                            onClick = { stores = stores.filterNot { it == st } },
                            label = { Text(st) },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Quitar $st", modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                Text("Toca una marca para quitarla.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { Button(onClick = { onSave(stores) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
