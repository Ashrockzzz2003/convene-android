@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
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
                        status = "Live",
                        statusTone = StatusTone.Positive,
                    )
                    if (item.event.description.isNotBlank()) {
                        Text(item.event.description, style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        item.event.statusSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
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
                )
            }
        }
    }
}
