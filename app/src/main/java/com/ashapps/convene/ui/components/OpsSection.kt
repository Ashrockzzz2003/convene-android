package com.ashapps.convene.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun OpsSection(
    onStatus: () -> Unit,
    onNotify: () -> Unit,
    onStaff: (() -> Unit)? = null,
    onEntries: (() -> Unit)? = null,
    entryCount: Int = 0,
    onPosters: (() -> Unit)? = null,
    onProposePoster: (() -> Unit)? = null,
    onFinance: (() -> Unit)? = null,
    statusEnabled: Boolean = true,
    notifyEnabled: Boolean = true,
    staffEnabled: Boolean = true,
    entriesEnabled: Boolean = true,
    postersEnabled: Boolean = true,
    proposePosterEnabled: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
        DetailSectionLabel("Ops")
        Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
            if (onStaff != null) {
                OpsRow(
                    title = "People",
                    supporting = if (staffEnabled) "Who is on this place" else "Not available for your role",
                    icon = Icons.Outlined.Groups,
                    onClick = onStaff,
                    enabled = staffEnabled,
                )
            }
            OpsRow(
                title = "Status updates",
                supporting = if (statusEnabled) "Timeline & notes" else "Not available for your role",
                icon = Icons.Outlined.Timeline,
                onClick = onStatus,
                enabled = statusEnabled,
            )
            OpsRow(
                title = "Notify",
                supporting = if (notifyEnabled) "Message involved staff" else "Not available for your role",
                icon = Icons.Outlined.Campaign,
                onClick = onNotify,
                enabled = notifyEnabled,
            )
            if (onEntries != null) {
                OpsRow(
                    title = "Entries",
                    supporting = if (entriesEnabled) {
                        "$entryCount checked in"
                    } else {
                        "Not available for your role"
                    },
                    icon = Icons.Outlined.HowToReg,
                    onClick = onEntries,
                    enabled = entriesEnabled,
                )
            }
            if (onPosters != null) {
                OpsRow(
                    title = "Posters",
                    supporting = if (postersEnabled) "Artwork for this place" else "Not available for your role",
                    icon = Icons.Outlined.Groups,
                    onClick = onPosters,
                    enabled = postersEnabled,
                )
            }
            if (onFinance != null) {
                OpsRow(
                    title = "Finance",
                    supporting = "Spend and bills for this place",
                    icon = Icons.Outlined.Campaign,
                    onClick = onFinance,
                )
            }
            if (onProposePoster != null) {
                OpsRow(
                    title = "Propose poster",
                    supporting = if (proposePosterEnabled) {
                        "Start a Design artwork request"
                    } else {
                        "Not available for your role"
                    },
                    icon = Icons.Outlined.Campaign,
                    onClick = onProposePoster,
                    enabled = proposePosterEnabled,
                )
            }
        }
    }
}

@Composable
private fun OpsRow(
    title: String,
    supporting: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aclDimmed(enabled)
            .clickable(enabled = enabled, onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            Modifier.padding(ConveneSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (enabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                contentColor = if (enabled) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.padding(ConveneSpacing.md),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
