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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.DirectoryUser
import com.example.data.Employee
import com.example.data.Folio
import com.example.data.FolioStatus
import com.example.data.Goal
import com.example.data.GoalStatus
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.KpiCard
import com.example.ui.components.LiveSyncPill
import com.example.ui.components.ProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.StackedDistributionBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.folioStatusColor
import com.example.ui.components.formatMxn

@Composable
fun DashboardScreen(
    userName: String,
    isSuperAdmin: Boolean,
    employeesState: UiState<List<Employee>>,
    goalsState: UiState<List<Goal>>,
    foliosState: UiState<List<Folio>>,
    directoryUsersState: UiState<List<DirectoryUser>>,
    formsCount: Int = 0,
    learningCompleted: Int = 0,
    learningTotal: Int = 0,
    isBusy: Boolean,
    onNavigateFolios: () -> Unit,
    onNavigateGoals: () -> Unit,
    onNavigateTeam: () -> Unit,
    onNavigateCloud: () -> Unit,
    onNavigateForms: () -> Unit = {},
    onNavigateLearning: () -> Unit = {},
    onSeedInitialData: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val employees = (employeesState as? UiState.Success)?.data.orEmpty()
    val goals = (goalsState as? UiState.Success)?.data.orEmpty()
    val folios = (foliosState as? UiState.Success)?.data.orEmpty()
    val dirUsers = (directoryUsersState as? UiState.Success)?.data.orEmpty()

    val anyError = (foliosState as? UiState.Error)?.message
        ?: (goalsState as? UiState.Error)?.message
        ?: (employeesState as? UiState.Error)?.message
        ?: (directoryUsersState as? UiState.Error)?.message

    val pendingFolios = folios.count { it.parsedStatus == FolioStatus.PENDIENTE }
    val reviewFolios = folios.count { it.parsedStatus == FolioStatus.EN_REVISION }
    val approvedFolios = folios.count { it.parsedStatus == FolioStatus.APROBADO }
    val rejectedFolios = folios.count { it.parsedStatus == FolioStatus.RECHAZADO }
    val totalFoliosAmount = folios.sumOf { it.amount }

    val activeEmployees = employees.count { it.active }
    val avgGoalProgress = if (goals.isEmpty()) 0f else goals.map { it.progressFraction }.average().toFloat()
    val completedGoals = goals.count { it.parsedStatus == GoalStatus.COMPLETADA }
    val isWorkspaceEmpty = employees.isEmpty() && goals.isEmpty() && folios.isEmpty()
    val allLoaded = employeesState is UiState.Success && goalsState is UiState.Success &&
        foliosState is UiState.Success && directoryUsersState is UiState.Success

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Executive Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_dashboard_banner),
                    contentDescription = "Resumen Grupo Evasoft",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF071A2F).copy(alpha = 0.9f),
                                    Color(0xFF071A2F).copy(alpha = 0.35f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiveSyncPill()
                        Text(
                            text = "GRUPO EVASOFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hola, ${userName.substringBefore(" ").ifBlank { "Admin" }}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (folios.isEmpty()) "Listo para registrar operación diaria"
                        else "Total en folios: ${formatMxn(totalFoliosAmount)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCCFBF1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (anyError != null) {
            item { ErrorStateView(message = anyError) }
        }

        // Seed prompt when empty (Super Admin only)
        if (isSuperAdmin && allLoaded && isWorkspaceEmpty) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Inicializar espacio en la nube",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "Carga empleados, metas y folios de ejemplo en Firebase Firestore para explorar todos los módulos al instante.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        FilledTonalButton(
                            onClick = onSeedInitialData,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("dashboard_seed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cargar datos iniciales ahora")
                        }
                    }
                }
            }
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        label = "Folios",
                        value = folios.size.toString(),
                        subtitle = "$pendingFolios pendientes",
                        icon = Icons.AutoMirrored.Rounded.Assignment,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateFolios
                    )
                    KpiCard(
                        label = "Metas KPI",
                        value = "${(avgGoalProgress * 100).toInt()}%",
                        subtitle = "$completedGoals/${goals.size} completadas",
                        icon = Icons.Rounded.Flag,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateGoals
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        label = "Empleados",
                        value = activeEmployees.toString(),
                        subtitle = "de ${employees.size} registrados",
                        icon = Icons.Rounded.Badge,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateTeam
                    )
                    KpiCard(
                        label = "Usuarios",
                        value = dirUsers.size.toString(),
                        subtitle = "Directorio operativo",
                        icon = Icons.Rounded.Group,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateTeam
                    )
                }
            }
        }

        // Workplace Tools (Formatos & Aprendizaje)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "Entorno de trabajo")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        label = "Formatos",
                        value = formsCount.toString(),
                        subtitle = "6 plantillas PDF",
                        icon = Icons.Rounded.Description,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_forms_card"),
                        onClick = onNavigateForms
                    )
                    KpiCard(
                        label = "Aprendizaje",
                        value = "$learningCompleted/$learningTotal",
                        subtitle = "Guías y SOPs",
                        icon = Icons.Rounded.School,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_learning_card"),
                        onClick = onNavigateLearning
                    )
                }
            }
        }

        // Analytics Overview Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProgressRing(
                        progress = avgGoalProgress,
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        size = 82.dp,
                        strokeWidth = 9.dp,
                        label = "${(avgGoalProgress * 100).toInt()}%"
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Distribución de Folios",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StackedDistributionBar(
                            segments = listOf(
                                approvedFolios to MaterialTheme.colorScheme.secondary,
                                reviewFolios to MaterialTheme.colorScheme.primary,
                                pendingFolios to MaterialTheme.colorScheme.tertiary,
                                rejectedFolios to MaterialTheme.colorScheme.error
                            ),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LegendDot("Aprob. $approvedFolios", MaterialTheme.colorScheme.secondary)
                            LegendDot("Rev. $reviewFolios", MaterialTheme.colorScheme.primary)
                            LegendDot("Pend. $pendingFolios", MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }

        // Quick Exports Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Reportes rápidos",
                    actionLabel = "Ver Nube",
                    onAction = onNavigateCloud
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = onExportCsv,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_export_csv"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("CSV")
                    }
                    FilledTonalButton(
                        onClick = onExportPdf,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dashboard_export_pdf"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PDF")
                    }
                }
            }
        }

        // Recent Folios
        item {
            SectionHeader(
                title = "Folios recientes",
                actionLabel = "Ver todos",
                onAction = onNavigateFolios
            )
        }

        if (folios.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Sin folios todavía",
                    subtitle = "Crea tu primer folio operativo con foto comprimida o carga los datos iniciales.",
                    actionLabel = "Ir a Folios",
                    onAction = onNavigateFolios
                )
            }
        } else {
            items(folios.take(4), key = { it.id }) { folio ->
                Card(
                    onClick = onNavigateFolios,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = folio.folioNumber,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = folio.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${folio.category} • ${formatMxn(folio.amount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusBadge(
                            text = folio.parsedStatus.label,
                            color = folioStatusColor(folio.parsedStatus)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
