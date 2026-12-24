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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PictureAsPdf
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
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.BusinessUnit
import com.example.data.CashPreliminaryCard
import com.example.data.DailyValuesCut
import com.example.data.DefaultOrgCatalog
import com.example.data.FinanceEngine
import com.example.data.SalesChannel
import com.example.ui.components.ApprovalFooterRow
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMxn

@Composable
fun CortesCajaScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    dailyCuts: List<DailyValuesCut>,
    preliminaryCuts: List<CashPreliminaryCard>,
    isBusy: Boolean,
    onSaveDailyCut: (DailyValuesCut) -> Unit,
    onSavePreliminaryCut: (CashPreliminaryCard) -> Unit,
    onSubmitDailyCut: (DailyValuesCut) -> Unit = {},
    onSubmitPrelimCut: (CashPreliminaryCard) -> Unit = {},
    onExportDailyPdf: (DailyValuesCut, String) -> Unit,
    onExportPrelimPdf: (CashPreliminaryCard, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val canSeeFullCut = session.accessLevel.canAccess(AccessLevel.JEFATURA)
    var selectedTab by remember { mutableIntStateOf(if (canSeeFullCut) 0 else 1) } // 0 = Corte del Día, 1 = Preliminar
    var showDailySheet by remember { mutableStateOf(false) }
    var showPrelimSheet by remember { mutableStateOf(false) }

    val defaultUnitId = if (session.unitId == DefaultOrgCatalog.ALL_UNITS_ID) "dk_box" else session.unitId

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (selectedTab == 0 && canSeeFullCut) showDailySheet = true else showPrelimSheet = true },
                modifier = Modifier.testTag("add_cut_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nuevo corte")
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
            if (canSeeFullCut) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        label = { Text("Corte del día") }
                    )
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        label = { Text("Preliminar") }
                    )
                }
                Spacer(Modifier.height(10.dp))
            } else {
                Text("Solo Preliminar de Caja disponible para tu puesto.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
            }

            if (selectedTab == 0 && canSeeFullCut) {
                if (dailyCuts.isEmpty()) {
                    EmptyStateView(
                        title = "Sin cortes del día",
                        subtitle = "Registra el Corte de Valores Diarios por tienda, canal y gastos.",
                        actionLabel = "Nuevo corte del día",
                        onAction = { showDailySheet = true }
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(dailyCuts, key = { it.id }) { cut ->
                            val uName = units.firstOrNull { it.id == cut.unitId }?.name ?: DefaultOrgCatalog.unitName(cut.unitId)
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("${cut.folioCode} • $uName", style = MaterialTheme.typography.titleSmall)
                                            Text("${cut.date} • Turno ${cut.shift}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onExportDailyPdf(cut, uName) }, enabled = !isBusy) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Exportar PDF", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Venta total: ${formatMxn(cut.grossSalesTotal)}", fontWeight = FontWeight.Bold)
                                        Text("Gastos: ${formatMxn(cut.expensesTotal)}", color = MaterialTheme.colorScheme.error)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge("Voucher ${formatMxn(cut.digitalVoucherTotal)}", MaterialTheme.colorScheme.primary)
                                        StatusBadge("Efectivo ${formatMxn(cut.cashReceivedTotal)}", MaterialTheme.colorScheme.secondary)
                                        ApprovalStatusBadge(cut.parsedApprovalStatus)
                                    }
                                    ApprovalFooterRow(
                                        status = cut.parsedApprovalStatus,
                                        approvedBy = cut.approvedBy,
                                        approvalNote = cut.approvalNote,
                                        isBusy = isBusy,
                                        onSendForApproval = { onSubmitDailyCut(cut) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (preliminaryCuts.isEmpty()) {
                    EmptyStateView(
                        title = "Sin preliminares de caja",
                        subtitle = "Registra apertura, último pedido por canal y efectivo entregado.",
                        actionLabel = "Nuevo preliminar",
                        onAction = { showPrelimSheet = true }
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(preliminaryCuts, key = { it.id }) { card ->
                            val uName = units.firstOrNull { it.id == card.unitId }?.name ?: DefaultOrgCatalog.unitName(card.unitId)
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("${card.folioCode} • $uName", style = MaterialTheme.typography.titleSmall)
                                            Text("${card.date} • ${card.shift}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onExportPrelimPdf(card, uName) }, enabled = !isBusy) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Exportar PDF", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Text("Apertura: ${formatMxn(card.openingCash)}  •  Entregado: ${formatMxn(card.closingCashDelivered)}", style = MaterialTheme.typography.bodyMedium)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Entrega: ${card.deliveredBy}  |  Recibe: ${card.receivedBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                        ApprovalStatusBadge(card.parsedApprovalStatus)
                                    }
                                    ApprovalFooterRow(
                                        status = card.parsedApprovalStatus,
                                        approvedBy = card.approvedBy,
                                        approvalNote = card.approvalNote,
                                        isBusy = isBusy,
                                        onSendForApproval = { onSubmitPrelimCut(card) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDailySheet) {
        DailyValuesCutSheet(
            canPickUnit = session.accessLevel.canAccess(AccessLevel.GERENCIA),
            defaultUnitId = defaultUnitId,
            deliveredByDefault = session.displayName,
            units = units,
            onDismiss = { showDailySheet = false },
            onSave = { onSaveDailyCut(it); showDailySheet = false }
        )
    }

    if (showPrelimSheet) {
        PreliminaryCutSheet(
            canPickUnit = session.accessLevel.canAccess(AccessLevel.GERENCIA),
            defaultUnitId = defaultUnitId,
            deliveredByDefault = session.displayName,
            units = units,
            onDismiss = { showPrelimSheet = false },
            onSave = { onSavePreliminaryCut(it); showPrelimSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyValuesCutSheet(
    canPickUnit: Boolean,
    defaultUnitId: String,
    deliveredByDefault: String,
    units: List<BusinessUnit>,
    onDismiss: () -> Unit,
    onSave: (DailyValuesCut) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var unitId by remember { mutableStateOf(defaultUnitId) }
    var date by remember { mutableStateOf(FinanceEngine.todayStr()) }
    var shift by remember { mutableStateOf("Completo") }
    var cashPhys by remember { mutableStateOf("") }
    var bankTr by remember { mutableStateOf("") }
    var tpv by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf("4.7") }
    var complaints by remember { mutableStateOf("0") }
    var deliveredBy by remember { mutableStateOf(deliveredByDefault) }
    var receivedBy by remember { mutableStateOf("Emilio Darío Torres Angel") }

    val activeUnit = units.firstOrNull { it.id == unitId } ?: DefaultOrgCatalog.defaultUnits.first()
    val salesInputs = remember(unitId) { mutableStateMapOf<String, String>() }
    val expAmounts = remember { mutableStateMapOf<String, String>() }
    val expConcepts = remember { mutableStateMapOf<String, String>() }
    val expTickets = remember { mutableStateMapOf<String, Boolean>() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Corte de Valores Diarios", style = MaterialTheme.typography.headlineSmall)
            if (canPickUnit) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    units.forEach { u ->
                        FilterChip(selected = unitId == u.id, onClick = { unitId = u.id }, label = { Text(u.shortName) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = shift, onValueChange = { shift = it }, label = { Text("Turno") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            HorizontalDivider()
            Text("1. Ventas por Tienda y Canal (MXN)", style = MaterialTheme.typography.titleSmall)
            activeUnit.stores.forEach { store ->
                Text(store, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SalesChannel.entries.forEach { ch ->
                        val k = "$store::${ch.name}"
                        OutlinedTextField(
                            value = salesInputs[k] ?: "",
                            onValueChange = { salesInputs[k] = it },
                            label = { Text(ch.label) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.size(width = 112.dp, height = 60.dp)
                        )
                    }
                }
            }

            HorizontalDivider()
            Text("2. Valores Recibidos en Sucursal", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = cashPhys, onValueChange = { cashPhys = it }, label = { Text("Efectivo") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = bankTr, onValueChange = { bankTr = it }, label = { Text("Transf.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = tpv, onValueChange = { tpv = it }, label = { Text("TPV") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = rating, onValueChange = { rating = it }, label = { Text("Calif. apps") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = complaints, onValueChange = { complaints = it }, label = { Text("Reclamos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
            }

            HorizontalDivider()
            Text("3. Gastos del Día por Proveedor", style = MaterialTheme.typography.titleSmall)
            DefaultOrgCatalog.expenseSuppliers.forEach { sup ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = expConcepts[sup] ?: "",
                        onValueChange = { expConcepts[sup] = it },
                        label = { Text(sup) },
                        placeholder = { Text("Concepto") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = expAmounts[sup] ?: "",
                        onValueChange = { expAmounts[sup] = it },
                        label = { Text("$") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    Checkbox(checked = expTickets[sup] == true, onCheckedChange = { expTickets[sup] = it })
                }
            }

            OutlinedTextField(value = deliveredBy, onValueChange = { deliveredBy = it }, label = { Text("Entrega") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = receivedBy, onValueChange = { receivedBy = it }, label = { Text("Recibe") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        val storeMap = linkedMapOf<String, Map<String, Double>>()
                        activeUnit.stores.forEach { store ->
                            val chMap = linkedMapOf<String, Double>()
                            SalesChannel.entries.forEach { ch ->
                                val v = salesInputs["$store::${ch.name}"]?.toDoubleOrNull() ?: 0.0
                                if (v > 0.0) chMap[ch.name] = v
                            }
                            if (chMap.isNotEmpty()) storeMap[store] = chMap
                        }
                        val expMap = linkedMapOf<String, Map<String, Any>>()
                        DefaultOrgCatalog.expenseSuppliers.forEach { sup ->
                            val amt = expAmounts[sup]?.toDoubleOrNull() ?: 0.0
                            val concept = expConcepts[sup].orEmpty().trim()
                            if (amt > 0.0 || concept.isNotEmpty()) {
                                expMap[sup] = mapOf(
                                    "concept" to concept,
                                    "amount" to amt,
                                    "hasTicket" to (expTickets[sup] == true)
                                )
                            }
                        }
                        onSave(
                            DailyValuesCut(
                                unitId = unitId,
                                date = date.trim().ifBlank { FinanceEngine.todayStr() },
                                shift = shift.trim().ifBlank { "Completo" },
                                storeSales = storeMap,
                                cashPhysicalReceived = cashPhys.toDoubleOrNull() ?: 0.0,
                                bankTransferReceived = bankTr.toDoubleOrNull() ?: 0.0,
                                terminalCardReceived = tpv.toDoubleOrNull() ?: 0.0,
                                supplierExpenses = expMap,
                                appRatingAvg = (rating.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 5.0),
                                complaintsCount = (complaints.toIntOrNull() ?: 0).coerceAtLeast(0),
                                deliveredBy = deliveredBy,
                                receivedBy = receivedBy
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("save_daily_cut_button")
                ) { Text("Guardar corte") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreliminaryCutSheet(
    canPickUnit: Boolean,
    defaultUnitId: String,
    deliveredByDefault: String,
    units: List<BusinessUnit>,
    onDismiss: () -> Unit,
    onSave: (CashPreliminaryCard) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var unitId by remember { mutableStateOf(defaultUnitId) }
    var date by remember { mutableStateOf(FinanceEngine.todayStr()) }
    var shift by remember { mutableStateOf("Matutino") }
    var openingCash by remember { mutableStateOf("") }
    var closingCash by remember { mutableStateOf("") }
    var withdrawals by remember { mutableStateOf("") }
    var deliveredBy by remember { mutableStateOf(deliveredByDefault) }
    var receivedBy by remember { mutableStateOf("") }
    val activeUnit = units.firstOrNull { it.id == unitId } ?: DefaultOrgCatalog.defaultUnits.first()
    val orderNums = remember(unitId) { mutableStateMapOf<String, String>() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Preliminar de Caja (Tarjeta de Turno)", style = MaterialTheme.typography.headlineSmall)
            if (canPickUnit) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    units.forEach { u ->
                        FilterChip(selected = unitId == u.id, onClick = { unitId = u.id }, label = { Text(u.shortName) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = shift, onValueChange = { shift = it }, label = { Text("Turno") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = openingCash, onValueChange = { openingCash = it }, label = { Text("Efectivo inicial de caja (MXN)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Último # de pedido por tienda y canal", style = MaterialTheme.typography.titleSmall)
            val prelimChannels = listOf(SalesChannel.UBER, SalesChannel.DIDI_VOUCHER, SalesChannel.RAPPI, SalesChannel.VENTA_FISICA)
            activeUnit.stores.forEach { store ->
                Text(store, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    prelimChannels.forEach { ch ->
                        val k = "$store::${ch.name}"
                        OutlinedTextField(
                            value = orderNums[k] ?: "",
                            onValueChange = { orderNums[k] = it },
                            label = { Text(ch.label) },
                            placeholder = { Text("#") },
                            singleLine = true,
                            modifier = Modifier.size(width = 104.dp, height = 60.dp)
                        )
                    }
                }
            }
            OutlinedTextField(value = closingCash, onValueChange = { closingCash = it }, label = { Text("Efectivo entregado fin de turno (MXN)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = withdrawals, onValueChange = { withdrawals = it }, label = { Text("Observaciones / Retiros de caja") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = deliveredBy, onValueChange = { deliveredBy = it }, label = { Text("Entrega") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = receivedBy, onValueChange = { receivedBy = it }, label = { Text("Recibe") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        val map = linkedMapOf<String, Map<String, String>>()
                        activeUnit.stores.forEach { store ->
                            val chMap = linkedMapOf<String, String>()
                            prelimChannels.forEach { ch ->
                                val v = orderNums["$store::${ch.name}"].orEmpty().trim()
                                if (v.isNotEmpty()) chMap[ch.name] = v
                            }
                            if (chMap.isNotEmpty()) map[store] = chMap
                        }
                        onSave(
                            CashPreliminaryCard(
                                unitId = unitId,
                                date = date.trim().ifBlank { FinanceEngine.todayStr() },
                                shift = shift.trim().ifBlank { "Matutino" },
                                openingCash = openingCash.toDoubleOrNull() ?: 0.0,
                                lastOrderNumbers = map,
                                closingCashDelivered = closingCash.toDoubleOrNull() ?: 0.0,
                                withdrawalsNotes = withdrawals.ifBlank { null },
                                deliveredBy = deliveredBy,
                                receivedBy = receivedBy
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("save_prelim_cut_button")
                ) { Text("Guardar") }
            }
        }
    }
}
