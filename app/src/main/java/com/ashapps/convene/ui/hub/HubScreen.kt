@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.hub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.DetailCallout
import com.ashapps.convene.ui.components.DetailHeroCard
import com.ashapps.convene.ui.components.DetailHeroHeader
import com.ashapps.convene.ui.components.DetailMetricRow
import com.ashapps.convene.ui.components.DetailMetricTile
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.data.model.VenueType
import com.ashapps.convene.data.model.label
import com.ashapps.convene.ui.components.EnumFilterChips
import com.ashapps.convene.ui.components.FilterChipRow
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.SectionHeader
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.venue.VenueFormSheet
import androidx.compose.material3.FilterChip
import java.util.UUID

@Composable
fun HubScreen(
    onStaff: () -> Unit,
    onMyWork: (() -> Unit)? = null,
    onAccount: () -> Unit,
    onAllVenues: () -> Unit,
    onVenue: (UUID) -> Unit,
    canCreateVenue: Boolean = false,
    canShowHidden: Boolean = false,
    viewModel: HubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCreateVenue by remember { mutableStateOf(false) }
    var kindFilter by remember { mutableStateOf<VenueType?>(null) }
    val q = state.query
    val venues = state.venues.filter {
        (kindFilter == null || it.venueType == kindFilter) &&
            (q.isBlank() || it.name.contains(q, true))
    }
    val liveVenues = state.venues.count { it.latestStatusUpdate.message.isNotBlank() }

    ConveneRootScaffold(
        title = "Hub",
        subtitle = "Venues",
        onRefresh = viewModel::load,
        refreshing = state.refreshing,
        actions = {
            if (onMyWork != null) {
                IconButton(onMyWork) { Icon(Icons.Default.Assignment, "Work") }
            }
            IconButton(onStaff) { Icon(Icons.Default.People, "People") }
            IconButton(onAccount) { Icon(Icons.Default.Person, "Account") }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 168.dp),
                contentPadding = PaddingValues(ConveneSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
                verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    DetailHeroCard {
                        DetailHeroHeader(
                            title = "Ops home",
                            overline = "Hub",
                            status = if (state.refreshing) "Refreshing" else "Live",
                            statusTone = if (state.refreshing) StatusTone.Attention else StatusTone.Positive,
                        )
                        Text(
                            "Browse venues and jump into staff.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        DetailMetricRow {
                            DetailMetricTile("Venues", state.venues.size.toString(), StatusTone.Info)
                            DetailMetricTile("Active", liveVenues.toString(), StatusTone.Positive)
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SearchField(q, viewModel::search, "Search venues")
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EnumFilterChips(
                        options = VenueType.entries,
                        selected = kindFilter,
                        onSelect = { kindFilter = it },
                        label = { it.label() },
                    )
                }
                if (canShowHidden) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FilterChipRow {
                            FilterChip(
                                selected = state.includeHidden,
                                onClick = { viewModel.setIncludeHidden(!state.includeHidden) },
                                label = { Text("Show hidden venues") },
                            )
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HubSectionHeader(
                        title = "Venues",
                        count = venues.size,
                        onViewAll = onAllVenues,
                    )
                }
                items(venues, key = { it.id }) { venue ->
                    VenueCard(
                        venue = venue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 176.dp)
                            .clickable { onVenue(venue.id) },
                    )
                }
                item {
                    NewVenueCard(
                        enabled = canCreateVenue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 176.dp)
                            .then(
                                if (canCreateVenue) {
                                    Modifier.clickable { showCreateVenue = true }
                                } else {
                                    Modifier
                                },
                            ),
                    )
                }
                if (!canCreateVenue) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        DetailCallout("Venue create/edit is limited to general admins.")
                    }
                }
                if (venues.isEmpty() && q.isNotBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState("No venues match your search.")
                    }
                }
            }
        }
    }
    if (showCreateVenue && canCreateVenue) {
        ConveneModalBottomSheet(onDismissRequest = { showCreateVenue = false }) {
            VenueFormSheet(
                isSaving = state.saving,
                errorMessage = state.saveError,
                onSave = { draft ->
                    viewModel.createVenue(draft) { showCreateVenue = false }
                },
            )
        }
    }
}

@Composable
private fun HubSectionHeader(
    title: String,
    count: Int,
    onViewAll: () -> Unit,
) {
    SectionHeader(
        title = title,
        count = count,
        onViewAll = onViewAll,
        modifier = Modifier.padding(top = ConveneSpacing.xs),
    )
}
