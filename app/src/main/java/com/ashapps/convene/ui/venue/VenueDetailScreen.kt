@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.venue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueEvent
import com.ashapps.convene.ui.components.AclLockedHint
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.TonalStatusChip
import com.ashapps.convene.ui.components.aclDimmed
import com.ashapps.convene.ui.hub.HubViewModel
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun VenueDetailScreen(
    venue: Venue,
    events: List<VenueEvent>,
    onBack: () -> Unit,
    onEvent: (UUID) -> Unit,
    onStatus: () -> Unit = {},
    onStaff: () -> Unit = {},
    onNotify: () -> Unit = {},
    onPosters: () -> Unit = {},
    onProposePoster: () -> Unit = {},
    canEditVenue: Boolean = false,
    viewModel: HubViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showEdit by remember { mutableStateOf(false) }
    // Prefer refreshed venue from hub state after edits.
    val current = state.venues.firstOrNull { it.id == venue.id } ?: venue

    DetailContentScaffold(
        title = "Hub › Venue",
        onBack = onBack,
        subtitle = current.venueType.name.replace('_', ' '),
        onRefresh = { viewModel.load() },
        refreshing = state.refreshing,
        actions = {
            IconButton(
                onClick = { if (canEditVenue) showEdit = true },
                enabled = canEditVenue,
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Edit venue",
                    modifier = Modifier.aclDimmed(canEditVenue),
                )
            }
        },
    ) {
        LazyColumn(
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = current.name,
                        overline = current.venueType.name.replace('_', ' '),
                        status = "Live",
                        statusTone = StatusTone.Info,
                    )
                    Text(current.description, style = MaterialTheme.typography.bodyLarge)
                }
            }
            item { DetailCallout(current.latestStatusUpdate.message) }
            item {
                DetailMetricRow {
                    DetailMetricTile("Items", current.itemCount.toString(), StatusTone.Info)
                    DetailMetricTile("Finance", current.financeItemCount.toString(), StatusTone.Attention)
                    DetailMetricTile("Design", current.designItemCount.toString(), StatusTone.Positive)
                }
            }
            item {
                OpsSection(
                    onStatus = onStatus,
                    onNotify = onNotify,
                    onStaff = onStaff,
                    onPosters = onPosters,
                    onProposePoster = onProposePoster,
                )
            }
            if (!canEditVenue) {
                item { AclLockedHint("Venue edits require general admin") }
            }
            item { DetailSectionLabel("Events · ${events.size}") }
            items(events, key = { it.id }) { event ->
                VenueEventRow(
                    event = event,
                    modifier = Modifier.clickable { onEvent(event.id) },
                )
            }
            if (events.isEmpty()) item { EmptyState("No events scheduled at this venue.") }
        }
    }
    if (showEdit) {
        ConveneModalBottomSheet(onDismissRequest = { showEdit = false }) {
            VenueFormSheet(
                initial = current,
                isSaving = state.saving,
                errorMessage = state.saveError,
                onSave = { draft ->
                    viewModel.updateVenue(current.id, draft) { showEdit = false }
                },
            )
        }
    }
}

@Composable
private fun VenueEventRow(
    event: VenueEvent,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Event,
                    contentDescription = null,
                    modifier = Modifier.padding(ConveneSpacing.md),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(event.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    event.statusSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
                TonalStatusChip(
                    text = "${event.speakerCount} speakers",
                    tone = StatusTone.Info,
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
