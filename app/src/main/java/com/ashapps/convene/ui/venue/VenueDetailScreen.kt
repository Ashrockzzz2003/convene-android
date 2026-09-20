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
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueEvent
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
) {
    DetailContentScaffold("Hub › Venue", onBack, subtitle = venue.venueType.name.replace('_', ' ')) {
        LazyColumn(
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = venue.name,
                        overline = venue.venueType.name.replace('_', ' '),
                        status = "Live",
                        statusTone = StatusTone.Info,
                    )
                    Text(venue.description, style = MaterialTheme.typography.bodyLarge)
                }
            }
            item { DetailCallout(venue.latestStatusUpdate.message) }
            item {
                DetailMetricRow {
                    DetailMetricTile("Items", venue.itemCount.toString(), StatusTone.Info)
                    DetailMetricTile("Finance", venue.financeItemCount.toString(), StatusTone.Attention)
                    DetailMetricTile("Design", venue.designItemCount.toString(), StatusTone.Positive)
                }
            }
            item { OpsSection(onStatus = onStatus, onNotify = onNotify, onStaff = onStaff) }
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
