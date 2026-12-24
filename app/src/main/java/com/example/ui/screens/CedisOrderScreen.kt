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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.CedisOrder
import com.example.data.CedisOrderStatus
import com.example.data.DefaultOrgCatalog
import com.example.data.FinanceEngine
import com.example.ui.components.ApprovalFooterRow
import com.example.ui.components.ApprovalStatusBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatMxn

@Composable
fun CedisOrderScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    orders: List<CedisOrder>,
    isBusy: Boolean,
    onSaveOrder: (CedisOrder) -> Unit,
    onSubmitOrder: (CedisOrder) -> Unit = {},
    onExportPdf: (CedisOrder, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<CedisOrder?>(null) }
    val canSeeCost = session.accessLevel.canAccess(AccessLevel.GERENCIA)
    val defaultUnitId = if (session.unitId == DefaultOrgCatalog.ALL_UNITS_ID) "dk_box" else session.unitId

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingOrder = null; showEditor = true },
                modifier = Modifier.testTag("add_cedis_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nuevo pedido CEDIS")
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
                text = "13 proveedores oficiales • Existencia, Pedido y Mermas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            if (orders.isEmpty()) {
                EmptyStateView(
                    title = "Sin pedidos a CEDIS",
                    subtitle = "Levanta existencias, pedidos y mermas por proveedor.",
                    actionLabel = "Crear pedido CEDIS",
                    onAction = { editingOrder = null; showEditor = true }
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(orders, key = { it.id }) { order ->
                        val uName = units.firstOrNull { it.id == order.unitId }?.name ?: DefaultOrgCatalog.unitName(order.unitId)
                        Card(
                            onClick = { editingOrder = order; showEditor = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${order.folioCode} • $uName", style = MaterialTheme.typography.titleSmall)
                                        Text("Solicitud: ${order.requestDate} • Entrega: ${order.deliveryDate.ifBlank { "Pend." }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onExportPdf(order, uName) }, enabled = !isBusy) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Exportar PDF CEDIS", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(
                                        text = order.parsedStatus.label,
                                        color = when (order.parsedStatus) {
                                            CedisOrderStatus.SOLICITADO -> MaterialTheme.colorScheme.tertiary
                                            CedisOrderStatus.AUTORIZADO -> MaterialTheme.colorScheme.primary
                                            CedisOrderStatus.ENTREGADO -> MaterialTheme.colorScheme.secondary
                                        }
                                    )
                                    Text("${order.requestedItemCount} insumos pedidos • ${"%.1f".format(order.totalMermasCount)} mermas", style = MaterialTheme.typography.labelSmall)
                                }
                                if (canSeeCost && order.estimatedTotalCost > 0.0) {
                                    Text("Costo producción estimado: ${formatMxn(order.estimatedTotalCost)}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ApprovalStatusBadge(order.parsedApprovalStatus)
                                }
                                ApprovalFooterRow(
                                    status = order.parsedApprovalStatus,
                                    approvedBy = order.approvedBy,
                                    approvalNote = order.approvalNote,
                                    isBusy = isBusy,
                                    onSendForApproval = { onSubmitOrder(order) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        CedisOrderEditorSheet(
            initial = editingOrder,
            canPickUnit = session.accessLevel.canAccess(AccessLevel.GERENCIA),
            canSeeCost = canSeeCost,
            defaultUnitId = defaultUnitId,
            requestedByDefault = session.displayName,
            units = units,
            onDismiss = { showEditor = false },
            onSave = { onSaveOrder(it); showEditor = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CedisOrderEditorSheet(
    initial: CedisOrder?,
    canPickUnit: Boolean,
    canSeeCost: Boolean,
    defaultUnitId: String,
    requestedByDefault: String,
    units: List<BusinessUnit>,
    onDismiss: () -> Unit,
    onSave: (CedisOrder) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var unitId by remember(initial) { mutableStateOf(initial?.unitId ?: defaultUnitId) }
    var requestDate by remember(initial) { mutableStateOf(initial?.requestDate ?: FinanceEngine.todayStr()) }
    var deliveryDate by remember(initial) { mutableStateOf(initial?.deliveryDate ?: "") }
    var status by remember(initial) { mutableStateOf(initial?.parsedStatus ?: CedisOrderStatus.SOLICITADO) }
    var totalCost by remember(initial) { mutableStateOf(if ((initial?.estimatedTotalCost ?: 0.0) > 0) initial!!.estimatedTotalCost.toString() else "") }
    var observations by remember(initial) { mutableStateOf(initial?.observations ?: "") }
    var requestedBy by remember(initial) { mutableStateOf(initial?.requestedBy?.ifBlank { requestedByDefault } ?: requestedByDefault) }
    var search by remember { mutableStateOf("") }
    var expandedSupplier by remember { mutableStateOf<String?>(DefaultOrgCatalog.cedisCatalogBySupplier.keys.first()) }
    var extraDesc by remember { mutableStateOf("") }
    var extraPedido by remember { mutableStateOf("") }

    val exMap = remember(initial) { mutableStateMapOf<String, String>().apply { initial?.items?.forEach { (k, v) -> if ((v["existencia"] ?: 0.0) > 0) put(k, v["existencia"].toString()) } } }
    val peMap = remember(initial) { mutableStateMapOf<String, String>().apply { initial?.items?.forEach { (k, v) -> if ((v["pedido"] ?: 0.0) > 0) put(k, v["pedido"].toString()) } } }
    val meMap = remember(initial) { mutableStateMapOf<String, String>().apply { initial?.items?.forEach { (k, v) -> if ((v["merma"] ?: 0.0) > 0) put(k, v["merma"].toString()) } } }
    var extraItems by remember(initial) { mutableStateOf(initial?.extraordinaryItems ?: emptyList()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (initial == null) "Nuevo Pedido a CEDIS" else "Editar ${initial.folioCode}", style = MaterialTheme.typography.headlineSmall)
            if (canPickUnit) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    units.forEach { u ->
                        FilterChip(selected = unitId == u.id, onClick = { unitId = u.id }, label = { Text(u.shortName) })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = requestDate, onValueChange = { requestDate = it }, label = { Text("Fecha solicitud") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = deliveryDate, onValueChange = { deliveryDate = it }, label = { Text("Fecha entrega") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            if (canSeeCost) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CedisOrderStatus.entries.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                    }
                }
                OutlinedTextField(
                    value = totalCost,
                    onValueChange = { totalCost = it },
                    label = { Text("Costo total de producción (MXN)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Buscar insumo en los 13 proveedores...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DefaultOrgCatalog.cedisCatalogBySupplier.forEach { (supplier, products) ->
                val filteredProducts = if (search.isBlank()) products else products.filter { it.lowercase().contains(search.trim().lowercase()) }
                if (filteredProducts.isNotEmpty()) {
                    val isOpen = search.isNotBlank() || expandedSupplier == supplier
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$supplier (${filteredProducts.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                IconButton(onClick = { expandedSupplier = if (isOpen) null else supplier }) {
                                    Icon(if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = supplier)
                                }
                            }
                            if (isOpen) {
                                filteredProducts.forEach { prod ->
                                    val key = "$supplier::$prod"
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(prod, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedTextField(value = exMap[key] ?: "", onValueChange = { exMap[key] = it }, label = { Text("Exist.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                            OutlinedTextField(value = peMap[key] ?: "", onValueChange = { peMap[key] = it }, label = { Text("Pedido") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                            OutlinedTextField(value = meMap[key] ?: "", onValueChange = { meMap[key] = it }, label = { Text("Merma") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text("Insumos extraordinarios", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = extraDesc, onValueChange = { extraDesc = it }, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.weight(1.4f))
                OutlinedTextField(value = extraPedido, onValueChange = { extraPedido = it }, label = { Text("Ped.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(0.6f))
                Button(onClick = {
                    if (extraDesc.isNotBlank()) {
                        extraItems = extraItems + mapOf("description" to extraDesc.trim(), "existencia" to "0", "pedido" to extraPedido.ifBlank { "1" }, "merma" to "0")
                        extraDesc = ""; extraPedido = ""
                    }
                }) { Text("+") }
            }
            extraItems.forEach { ex ->
                Text("• ${ex["description"]} (Ped: ${ex["pedido"]})", style = MaterialTheme.typography.bodySmall)
            }

            OutlinedTextField(value = observations, onValueChange = { observations = it }, label = { Text("Observaciones y justificación de mermas") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = requestedBy, onValueChange = { requestedBy = it }, label = { Text("Solicita") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        val allKeys = (exMap.keys + peMap.keys + meMap.keys).distinct()
                        val itemMap = linkedMapOf<String, Map<String, Double>>()
                        allKeys.forEach { k ->
                            val ex = exMap[k]?.toDoubleOrNull() ?: 0.0
                            val pe = peMap[k]?.toDoubleOrNull() ?: 0.0
                            val me = meMap[k]?.toDoubleOrNull() ?: 0.0
                            if (ex > 0 || pe > 0 || me > 0) {
                                itemMap[k] = mapOf("existencia" to ex, "pedido" to pe, "merma" to me)
                            }
                        }
                        onSave(
                            (initial ?: CedisOrder()).copy(
                                unitId = unitId,
                                requestDate = requestDate.trim().ifBlank { FinanceEngine.todayStr() },
                                deliveryDate = deliveryDate.trim(),
                                status = status.name,
                                items = itemMap,
                                extraordinaryItems = extraItems,
                                estimatedTotalCost = totalCost.toDoubleOrNull() ?: 0.0,
                                observations = observations.ifBlank { null },
                                requestedBy = requestedBy
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("save_cedis_button")
                ) { Text("Guardar pedido") }
            }
        }
    }
}
