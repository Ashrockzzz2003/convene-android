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
) {
    Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
        DetailSectionLabel("Ops")
        Column(verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm)) {
            if (onProposePoster != null) {
                OpsRow(
                    title = "Propose poster",
                    supporting = "Start a PR artwork request",
                    icon = Icons.Outlined.Campaign,
                    onClick = onProposePoster,
                )
            }
            if (onPosters != null) {
                OpsRow(
                    title = "Posters",
                    supporting = "Artwork for this place",
                    icon = Icons.Outlined.Groups,
                    onClick = onPosters,
                )
            }
            if (onEntries != null) {
                OpsRow(
                    title = "Entries",
                    supporting = "$entryCount checked in",
                    icon = Icons.Outlined.HowToReg,
                    onClick = onEntries,
                )
            }
            if (onStaff != null) {
                OpsRow(
                    title = "Staff assignments",
                    supporting = "Who is on this",
                    icon = Icons.Outlined.Groups,
                    onClick = onStaff,
                )
            }
            OpsRow(
                title = "Status updates",
                supporting = "Timeline & notes",
                icon = Icons.Outlined.Timeline,
                onClick = onStatus,
            )
            OpsRow(
                title = "Notify",
                supporting = "Message involved staff",
                icon = Icons.Outlined.Campaign,
                onClick = onNotify,
            )
        }
    }
}

@Composable
private fun OpsRow(
    title: String,
    supporting: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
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
