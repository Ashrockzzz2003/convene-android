@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.transport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.CabTask
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.model.TransportRequestStatus
import com.ashapps.convene.ui.components.AclLockedHint
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailPrimaryAction
import com.ashapps.convene.ui.components.DetailSecondaryAction
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun TransportDetailScreen(
    task: CabTask,
    onBack: () -> Unit,
    onAssign: (TransportFleetAssignment) -> Unit,
    onClearAllotment: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    onReopenAsNew: () -> Unit,
    onReopenAsAllotted: () -> Unit,
    canAllot: Boolean = true,
    onStatus: () -> Unit = {},
    onNotify: () -> Unit = {},
) {
    var showAssign by remember { mutableStateOf(false) }
    val tone = task.status.tone()
    val editingFleet = task.status == TransportRequestStatus.ALLOTTED ||
        (task.status == TransportRequestStatus.CANCELLED && task.fleet != null)

    DetailContentScaffold("Transport › Cab", onBack, subtitle = task.status.name.replace('_', ' ')) {
        Column(
            Modifier.padding(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            DetailHeroCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                DetailHeroHeader(
                    title = task.title,
                    overline = "Transport",
                    status = task.status.name.replace('_', ' '),
                    statusTone = tone,
                )
                Text(
                    text = task.pickupLocation.name.replace('_', ' '),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                task.guestEmail?.takeIf { it.isNotBlank() }?.let { email ->
                    Text(
                        email,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                task.fleet?.let { fleet ->
                    Text(
                        "${fleet.carModel} · ${fleet.registrationNumber}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "${fleet.driverName} · ${fleet.driverContact}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            task.notes?.takeIf { it.isNotBlank() }?.let { DetailCallout(it) }
            task.cancellationReason?.takeIf { it.isNotBlank() }?.let {
                DetailCallout("Cancelled: $it")
            }

            DetailSectionLabel("Actions")
            when (task.status) {
                TransportRequestStatus.NEW -> {
                    DetailPrimaryAction(
                        "Assign cab",
                        onClick = { showAssign = true },
                        enabled = canAllot,
                    )
                    DetailSecondaryAction(
                        "Cancel request",
                        onClick = onCancel,
                        critical = true,
                        enabled = canAllot,
                    )
                }
                TransportRequestStatus.ALLOTTED -> {
                    DetailPrimaryAction("Complete trip", onClick = onComplete, enabled = canAllot)
                    DetailSecondaryAction(
                        "Edit fleet",
                        onClick = { showAssign = true },
                        enabled = canAllot,
                    )
                    DetailSecondaryAction(
                        "Clear allotment",
                        onClick = onClearAllotment,
                        enabled = canAllot,
                    )
                    DetailSecondaryAction(
                        "Cancel request",
                        onClick = onCancel,
                        critical = true,
                        enabled = canAllot,
                    )
                }
                TransportRequestStatus.CANCELLED -> {
                    DetailPrimaryAction("Re-open as new", onClick = onReopenAsNew, enabled = canAllot)
                    if (task.fleet != null) {
                        DetailSecondaryAction(
                            "Restore allotment",
                            onClick = onReopenAsAllotted,
                            enabled = canAllot,
                        )
                    }
                    DetailSecondaryAction(
                        "Allot cab again",
                        onClick = { showAssign = true },
                        enabled = canAllot,
                    )
                }
                TransportRequestStatus.DONE -> Unit
            }
            if (!canAllot && task.status != TransportRequestStatus.DONE) {
                AclLockedHint("Allotment requires transport admin")
            }
            OpsSection(onStatus = onStatus, onNotify = onNotify)
        }
    }
    if (showAssign && canAllot) {
        ConveneModalBottomSheet(onDismissRequest = { showAssign = false }) {
            AssignCabSheet(
                initial = task.fleet.takeIf { editingFleet },
                title = if (task.status == TransportRequestStatus.ALLOTTED) {
                    "Edit fleet"
                } else {
                    "Assign Cab"
                },
                confirmLabel = if (task.status == TransportRequestStatus.ALLOTTED) {
                    "Save fleet"
                } else {
                    "Assign"
                },
                onAssign = {
                    onAssign(it)
                    showAssign = false
                },
            )
        }
    }
}

internal fun TransportRequestStatus.tone(): StatusTone = when (this) {
    TransportRequestStatus.NEW -> StatusTone.Attention
    TransportRequestStatus.ALLOTTED -> StatusTone.Info
    TransportRequestStatus.DONE -> StatusTone.Positive
    TransportRequestStatus.CANCELLED -> StatusTone.Neutral
}
