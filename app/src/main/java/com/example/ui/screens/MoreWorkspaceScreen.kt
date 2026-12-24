package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ActiveMemberSession
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge

@Composable
fun MoreWorkspaceScreen(
    activeSession: ActiveMemberSession,
    foliosCount: Int,
    formsCount: Int,
    learningCompleted: Int,
    learningTotal: Int,
    goalsCount: Int,
    employeesCount: Int,
    onOpenGoals: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenCloud: () -> Unit,
    onOpenForms: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenFolios: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active Profile Card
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (activeSession.isSuperAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.AccountCircle,
                                contentDescription = "Perfil activo",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(activeSession.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            activeSession.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusBadge(
                        text = activeSession.role.label,
                        color = if (activeSession.isSuperAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Administración y operación")
        }

        item {
            WorkspaceNavCard(
                title = "Metas y KPIs",
                subtitle = "$goalsCount metas activas e indicadores del equipo",
                icon = Icons.Rounded.Flag,
                accentColor = MaterialTheme.colorScheme.secondary,
                onClick = onOpenGoals,
                modifier = Modifier.testTag("more_open_goals")
            )
        }
        item {
            WorkspaceNavCard(
                title = "Equipo y Accesos",
                subtitle = "$employeesCount empleados y lista blanca de correos Google",
                icon = Icons.Rounded.Group,
                accentColor = MaterialTheme.colorScheme.tertiary,
                onClick = onOpenTeam,
                modifier = Modifier.testTag("more_open_team")
            )
        }
        item {
            WorkspaceNavCard(
                title = "Nube y Reportes",
                subtitle = "Sincronización Firebase, carga inicial y exportación CSV/PDF",
                icon = Icons.Rounded.CloudDone,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenCloud,
                modifier = Modifier.testTag("more_open_cloud")
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(title = "Herramientas de trabajo")
        }

        item {
            WorkspaceNavCard(
                title = "Formatos y Checklists",
                subtitle = "$formsCount registros • 6 plantillas oficiales imprimibles en PDF",
                icon = Icons.Rounded.Description,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenForms,
                modifier = Modifier.testTag("more_open_forms")
            )
        }
        item {
            WorkspaceNavCard(
                title = "Centro de Aprendizaje",
                subtitle = "$learningCompleted/$learningTotal módulos completados • Guías y evaluaciones",
                icon = Icons.Rounded.School,
                accentColor = MaterialTheme.colorScheme.secondary,
                onClick = onOpenLearning,
                modifier = Modifier.testTag("more_open_learning")
            )
        }
        item {
            WorkspaceNavCard(
                title = "Folios y Evidencias",
                subtitle = "$foliosCount folios con fotografía comprimida",
                icon = Icons.AutoMirrored.Rounded.Assignment,
                accentColor = MaterialTheme.colorScheme.tertiary,
                onClick = onOpenFolios,
                modifier = Modifier.testTag("more_open_folios")
            )
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("more_sign_out_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión de Google")
            }
        }
    }
}

@Composable
private fun WorkspaceNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
