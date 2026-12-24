package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccessLevel
import com.example.data.ActiveMemberSession
import com.example.data.AppModule
import com.example.data.AttendanceRecord
import com.example.data.BusinessUnit
import com.example.data.CashPreliminaryCard
import com.example.data.CedisOrder
import com.example.data.DailyValuesCut
import com.example.data.DefaultOrgCatalog
import com.example.data.FinanceEngine
import com.example.data.ReportPeriod
import com.example.data.ShiftChecklist
import com.example.data.UnitOperatingCost
import com.example.data.WorkTask
import com.example.data.WorkTaskStatus
import com.example.ui.components.KpiCard
import com.example.ui.components.LiveSyncPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatMxn

private data class ModuleTile(
    val module: AppModule?,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun OpsHomeScreen(
    session: ActiveMemberSession,
    units: List<BusinessUnit>,
    dailyCuts: List<DailyValuesCut>,
    preliminaryCuts: List<CashPreliminaryCard>,
    cedisOrders: List<CedisOrder>,
    operatingCosts: List<UnitOperatingCost>,
    checklists: List<ShiftChecklist>,
    attendanceRecords: List<AttendanceRecord>,
    tasks: List<WorkTask>,
    learningCompleted: Int,
    learningTotal: Int,
    formsCount: Int,
    pendingApprovalsCount: Int = 0,
    onOpenModule: (AppModule) -> Unit,
    onOpenForms: () -> Unit,
    onOpenFolios: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = session.accessLevel
    val canSeeFinance = level.canAccess(AccessLevel.GERENCIA)
    val isJefaturaOnly = level == AccessLevel.JEFATURA
    val myUnit = units.firstOrNull { it.id == session.unitId }

    val weeklySummary = remember(units, dailyCuts, cedisOrders, operatingCosts, attendanceRecords, session) {
        val targetUnit = if (canSeeFinance) DefaultOrgCatalog.ALL_UNITS_ID else session.unitId
        FinanceEngine.calculate(
            period = ReportPeriod.SEMANAL,
            selectedUnitId = targetUnit,
            units = units,
            dailyCuts = dailyCuts,
            cedisOrders = cedisOrders,
            operatingCosts = operatingCosts,
            attendanceRecords = attendanceRecords
        )
    }

    val pendingTasks = tasks.count { it.parsedStatus != WorkTaskStatus.COMPLETADA }
    val today = remember { FinanceEngine.todayStr() }
    val checklistsToday = checklists.count { it.date == today }

    val tiles = buildList {
        if (level.canAccess(AccessLevel.DIRECCION)) {
            add(
                ModuleTile(
                    AppModule.DIRECCION_INFORMES, "Informes Dirección",
                    "P&L, impuestos apps y marcas", Icons.Rounded.Analytics,
                    MaterialTheme.colorScheme.primary, "tile_direccion", { onOpenModule(AppModule.DIRECCION_INFORMES) }
                )
            )
            add(
                ModuleTile(
                    AppModule.EQUIPO, "Personal y Accesos",
                    "Altas, puestos y unidades", Icons.Rounded.Group,
                    MaterialTheme.colorScheme.secondary, "tile_equipo", { onOpenModule(AppModule.EQUIPO) }
                )
            )
        } else if (level.canAccess(AccessLevel.GERENCIA)) {
            add(
                ModuleTile(
                    AppModule.GERENCIA_ESTADISTICAS, "Ventas y Costos",
                    "Unidades juntas y separadas", Icons.Rounded.Assessment,
                    MaterialTheme.colorScheme.primary, "tile_estadisticas", { onOpenModule(AppModule.GERENCIA_ESTADISTICAS) }
                )
            )
        }

        if (session.canApproveDocuments) {
            add(
                ModuleTile(
                    AppModule.APROBACIONES, "Aprobaciones",
                    if (pendingApprovalsCount > 0) "$pendingApprovalsCount por revisar y autorizar" else "Sin pendientes por aprobar",
                    Icons.Rounded.FactCheck,
                    MaterialTheme.colorScheme.error, "tile_aprobaciones", { onOpenModule(AppModule.APROBACIONES) }
                )
            )
        }

        if (level.canAccess(AccessLevel.GERENCIA)) {
            add(
                ModuleTile(
                    AppModule.PERSONAL_NOMINA, "Pre-nómina y Créditos",
                    "Asistencias y consumos", Icons.Rounded.Payments,
                    MaterialTheme.colorScheme.tertiary, "tile_nomina", { onOpenModule(AppModule.PERSONAL_NOMINA) }
                )
            )
            add(
                ModuleTile(
                    AppModule.SUPERVISION, "Visitas Supervisión",
                    "Equipos y evidencia fotográfica", Icons.Rounded.FactCheck,
                    MaterialTheme.colorScheme.secondary, "tile_supervision", { onOpenModule(AppModule.SUPERVISION) }
                )
            )
        } else if (level.canAccess(AccessLevel.JEFATURA)) {
            add(
                ModuleTile(
                    AppModule.ASISTENCIAS, "Asistencias",
                    "Pase de lista de unidad", Icons.Rounded.Badge,
                    MaterialTheme.colorScheme.tertiary, "tile_asistencias", { onOpenModule(AppModule.ASISTENCIAS) }
                )
            )
        }

        if (level.canAccess(AccessLevel.JEFATURA)) {
            add(
                ModuleTile(
                    AppModule.CORTE_VALORES, "Corte de Caja",
                    "Corte del día y preliminar", Icons.Rounded.PointOfSale,
                    MaterialTheme.colorScheme.primary, "tile_corte", { onOpenModule(AppModule.CORTE_VALORES) }
                )
            )
        } else {
            add(
                ModuleTile(
                    AppModule.CORTE_PRELIMINAR, "Preliminar de Caja",
                    "Tarjeta de turno y pedidos", Icons.Rounded.AccountBalanceWallet,
                    MaterialTheme.colorScheme.primary, "tile_preliminar", { onOpenModule(AppModule.CORTE_PRELIMINAR) }
                )
            )
        }

        add(
            ModuleTile(
                AppModule.PEDIDO_CEDIS, "Pedido a CEDIS",
                "13 proveedores y mermas", Icons.Rounded.LocalShipping,
                MaterialTheme.colorScheme.secondary, "tile_cedis", { onOpenModule(AppModule.PEDIDO_CEDIS) }
            )
        )
        add(
            ModuleTile(
                AppModule.CHECKLISTS, "Checklists",
                "Apertura, intermedio y cierre", Icons.Rounded.Checklist,
                MaterialTheme.colorScheme.tertiary, "tile_checklists", { onOpenModule(AppModule.CHECKLISTS) }
            )
        )
        add(
            ModuleTile(
                AppModule.TAREAS, "Tareas y Traspasos",
                "$pendingTasks pendientes con evidencia", Icons.Rounded.TaskAlt,
                MaterialTheme.colorScheme.primary, "tile_tareas", { onOpenModule(AppModule.TAREAS) }
            )
        )
        add(
            ModuleTile(
                AppModule.APRENDIZAJE, "Recetarios y NOM-251",
                "$learningCompleted/$learningTotal cursos listos", Icons.Rounded.School,
                MaterialTheme.colorScheme.secondary, "tile_aprendizaje", { onOpenModule(AppModule.APRENDIZAJE) }
            )
        )
        add(
            ModuleTile(
                null, "Formatos y Folios",
                "$formsCount formatos • plantillas PDF", Icons.Rounded.Description,
                MaterialTheme.colorScheme.tertiary, "tile_formatos", onOpenForms
            )
        )
        if (level.canAccess(AccessLevel.GERENCIA)) {
            add(
                ModuleTile(
                    AppModule.NUBE, "Nube y Exportes",
                    "Respaldos CSV y PDF", Icons.Rounded.CloudDone,
                    MaterialTheme.colorScheme.primary, "tile_nube", { onOpenModule(AppModule.NUBE) }
                )
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Role Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0B2545), Color(0xFF0F766E))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = session.jobPosition.label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                        LiveSyncPill()
                    }
                    Text(
                        text = "Hola, ${session.displayName.substringBefore(" ")}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = if (canSeeFinance) "Vista global • 4 unidades de negocio"
                        else "Unidad asignada: ${DefaultOrgCatalog.unitName(session.unitId)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCCFBF1)
                    )
                }
            }
        }

        // Role-scoped KPIs
        item {
            if (canSeeFinance) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            label = "Venta semanal",
                            value = formatMxn(weeklySummary.grossSales),
                            subtitle = "${"%.0f".format(weeklySummary.salesGoalAttainmentPct)}% de meta",
                            icon = Icons.Rounded.Analytics,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenModule(if (level.canAccess(AccessLevel.DIRECCION)) AppModule.DIRECCION_INFORMES else AppModule.GERENCIA_ESTADISTICAS) }
                        )
                        KpiCard(
                            label = "Costo prod.",
                            value = "${"%.1f".format(weeklySummary.productionCostPct)}%",
                            subtitle = "Meta ${"%.0f".format(weeklySummary.targetProdCostPct)}%",
                            icon = Icons.Rounded.LocalShipping,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenModule(AppModule.PEDIDO_CEDIS) }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            label = "Efectivo recibido",
                            value = formatMxn(weeklySummary.cashReceived),
                            subtitle = "DiDi Ef. + Física",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Tareas abiertas",
                            value = pendingTasks.toString(),
                            subtitle = "$checklistsToday checklists hoy",
                            icon = Icons.Rounded.TaskAlt,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenModule(AppModule.TAREAS) }
                        )
                    }
                }
            } else if (isJefaturaOnly && myUnit != null) {
                // Jefatura ONLY sees their unit's sales goal and production cost goal %
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Metas de ${myUnit.name}", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Meta de venta semanal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatMxn(myUnit.weeklySalesGoal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Meta costo producción", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${"%.0f".format(myUnit.prodCostTargetPct)}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            } else {
                // Cocina operational summary
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        label = "Tareas pendientes",
                        value = pendingTasks.toString(),
                        subtitle = "En tu unidad",
                        icon = Icons.Rounded.TaskAlt,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenModule(AppModule.TAREAS) }
                    )
                    KpiCard(
                        label = "Checklists hoy",
                        value = checklistsToday.toString(),
                        subtitle = "${preliminaryCuts.size} preliminares",
                        icon = Icons.Rounded.Checklist,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenModule(AppModule.CHECKLISTS) }
                    )
                }
            }
        }

        // Modules Grid (strictly filtered to user's RBAC level)
        item {
            SectionHeader(
                title = "Módulos disponibles",
                actionLabel = "Folios",
                onAction = onOpenFolios
            )
        }

        items(tiles.chunked(2).size) { rowIdx ->
            val pair = tiles.chunked(2)[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { tile ->
                    Card(
                        onClick = tile.onClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tile.testTag),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tile.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = tile.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
