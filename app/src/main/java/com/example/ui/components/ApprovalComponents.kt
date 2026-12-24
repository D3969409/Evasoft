package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ApprovalStatus

@Composable
fun approvalStatusColor(status: ApprovalStatus): Color = when (status) {
    ApprovalStatus.BORRADOR -> MaterialTheme.colorScheme.outline
    ApprovalStatus.ENVIADO -> MaterialTheme.colorScheme.tertiary
    ApprovalStatus.APROBADO -> MaterialTheme.colorScheme.secondary
    ApprovalStatus.RECHAZADO -> MaterialTheme.colorScheme.error
}

@Composable
fun ApprovalStatusBadge(
    status: ApprovalStatus,
    modifier: Modifier = Modifier
) {
    StatusBadge(
        text = status.label,
        color = approvalStatusColor(status),
        modifier = modifier
    )
}

@Composable
fun ApprovalFooterRow(
    status: ApprovalStatus,
    approvedBy: String?,
    approvalNote: String?,
    isBusy: Boolean,
    onSendForApproval: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!approvedBy.isNullOrBlank() && (status == ApprovalStatus.APROBADO || status == ApprovalStatus.RECHAZADO)) {
            Text(
                text = "${if (status == ApprovalStatus.APROBADO) "Aprobó" else "Rechazó"}: $approvedBy",
                style = MaterialTheme.typography.labelSmall,
                color = if (status == ApprovalStatus.APROBADO) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
            )
        }
        if (!approvalNote.isNullOrBlank()) {
            Text(
                text = "Observación: $approvalNote",
                style = MaterialTheme.typography.bodySmall,
                color = if (status == ApprovalStatus.RECHAZADO) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (status == ApprovalStatus.BORRADOR || status == ApprovalStatus.RECHAZADO) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onSendForApproval, enabled = !isBusy) {
                    Icon(Icons.Rounded.Send, contentDescription = "Enviar a aprobación", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (status == ApprovalStatus.RECHAZADO) "Reenviar a aprobación" else "Enviar a aprobación")
                }
            }
        }
    }
}
