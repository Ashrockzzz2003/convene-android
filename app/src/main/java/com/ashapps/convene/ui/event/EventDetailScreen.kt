@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ashapps.convene.data.model.EventSpeaker
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.OpsSection
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.theme.ConveneSpacing

@Composable
fun EventDetailScreen(
    item: HubEventItem,
    entryCount: Int,
    onBack: () -> Unit,
    onEntries: () -> Unit,
    onStatus: () -> Unit = {},
    onStaff: () -> Unit = {},
    onNotify: () -> Unit = {},
    onPosters: () -> Unit = {},
    onProposePoster: () -> Unit = {},
) {
    DetailContentScaffold("Hub › Event", onBack, subtitle = item.venueName) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
        ) {
            item {
                DetailHeroCard {
                    DetailHeroHeader(
                        title = item.event.name,
                        overline = item.venueName,
                        status = item.event.statusSummary.ifBlank { "Scheduled" },
                        statusTone = StatusTone.Positive,
                    )
                    if (item.event.description.isNotBlank()) {
                        Text(item.event.description, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            item {
                DetailMetricRow {
                    DetailMetricTile("Entries", entryCount.toString(), StatusTone.Info)
                    DetailMetricTile("Speakers", item.event.speakerCount.toString(), StatusTone.Attention)
                }
            }
            item {
                OpsSection(
                    onStatus = onStatus,
                    onNotify = onNotify,
                    onStaff = onStaff,
                    onEntries = onEntries,
                    entryCount = entryCount,
                    onPosters = onPosters,
                    onProposePoster = onProposePoster,
                )
            }
            if (item.event.speakers.isNotEmpty()) {
                item { DetailSectionLabel("Speakers · ${item.event.speakers.size}") }
                items(item.event.speakers, key = { it.id }) { speaker ->
                    SpeakerCard(speaker)
                }
            }
        }
    }
}

@Composable
private fun SpeakerCard(speaker: EventSpeaker) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(ConveneSpacing.md),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(speaker.name, style = MaterialTheme.typography.titleMedium)
            speaker.title?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                speaker.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                buildString {
                    append("Cab · ${speaker.transportStatus.replace('_', ' ')}")
                    append("  ·  Stay · ${speaker.accommodationState.replace('_', ' ')}")
                    speaker.roomNumber?.let { append(" ($it)") }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
