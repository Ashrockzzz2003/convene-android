@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.event

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.ui.components.DetailContentScaffold
import com.ashapps.convene.ui.components.DetailSectionLabel
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.aclDimmed
import com.ashapps.convene.ui.hub.EventListCard
import com.ashapps.convene.ui.hub.HubViewModel
import com.ashapps.convene.ui.theme.ConveneSpacing
import java.util.UUID

@Composable
fun AllEventsScreen(
    events: List<HubEventItem>,
    venues: List<Venue>,
    onBack: () -> Unit,
    onEvent: (UUID) -> Unit,
    canCreateEvent: Boolean = false,
    viewModel: HubViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    val visible = remember(events, query) {
        events
            .filter {
                query.isBlank() ||
                    it.event.name.contains(query, ignoreCase = true) ||
                    it.venueName.contains(query, ignoreCase = true) ||
                    it.event.statusSummary.contains(query, ignoreCase = true)
            }
            .sortedBy { it.event.startTime }
    }

    DetailContentScaffold(
        title = "Hub › Events",
        onBack = onBack,
        subtitle = "${events.size} scheduled",
        onRefresh = { viewModel.load() },
        refreshing = state.refreshing,
        actions = {
            IconButton(
                onClick = { if (canCreateEvent) showCreate = true },
                enabled = canCreateEvent,
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Create event",
                    modifier = Modifier.aclDimmed(canCreateEvent),
                )
            }
        },
    ) {
        LazyColumn(
            contentPadding = PaddingValues(ConveneSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ConveneSpacing.sm),
        ) {
            item {
                SearchField(query, { query = it }, "Search events or venues")
            }
            item { DetailSectionLabel("Upcoming · ${visible.size}") }
            items(visible, key = { it.event.id }) { item ->
                EventListCard(
                    item = item,
                    modifier = Modifier.clickable { onEvent(item.event.id) },
                )
            }
            if (visible.isEmpty()) {
                item {
                    EmptyState(
                        if (events.isEmpty()) {
                            "No upcoming events yet."
                        } else {
                            "No events match your search."
                        },
                    )
                }
            }
        }
    }
    if (showCreate && canCreateEvent) {
        ConveneModalBottomSheet(onDismissRequest = { showCreate = false }) {
            EventFormSheet(
                venues = venues,
                isSaving = state.saving,
                errorMessage = state.saveError,
                onSave = { draft ->
                    viewModel.createEvent(draft) { showCreate = false }
                },
            )
        }
    }
}
