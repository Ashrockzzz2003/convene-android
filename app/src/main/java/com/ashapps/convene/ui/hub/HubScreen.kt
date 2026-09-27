@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.hub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.ashapps.convene.ui.components.ConveneModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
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
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.SectionHeader
import com.ashapps.convene.ui.components.StatusTone
import com.ashapps.convene.ui.components.carouselPeekEffect
import com.ashapps.convene.ui.theme.ConveneSpacing
import com.ashapps.convene.ui.event.EventFormSheet
import com.ashapps.convene.ui.venue.VenueFormSheet
import java.util.UUID

@Composable
fun HubScreen(
    onStaff: () -> Unit,
    onAccount: () -> Unit,
    onAllVenues: () -> Unit,
    onAllEvents: () -> Unit,
    onVenue: (UUID) -> Unit,
    onEvent: (UUID) -> Unit,
    canCreateVenue: Boolean = false,
    canCreateEvent: Boolean = false,
    viewModel: HubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCreateVenue by remember { mutableStateOf(false) }
    var showCreateEvent by remember { mutableStateOf(false) }
    val q = state.query
    val venues = state.venues.filter { q.isBlank() || it.name.contains(q, true) }
    val events = state.events.filter {
        q.isBlank() || it.event.name.contains(q, true) || it.venueName.contains(q, true)
    }
    val venueCarouselCount = venues.size + 1
    val eventCarouselCount = events.size + 1
    val liveVenues = state.venues.count { it.latestStatusUpdate.message.isNotBlank() }

    ConveneRootScaffold(
        title = "Hub",
        subtitle = "Venues & events",
        onRefresh = viewModel::load,
        refreshing = state.refreshing,
        actions = {
            IconButton(onStaff) { Icon(Icons.Default.People, "Staff directory") }
            IconButton(onAccount) { Icon(Icons.Default.Person, "Account") }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                contentPadding = PaddingValues(ConveneSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(ConveneSpacing.md),
            ) {
                item {
                    DetailHeroCard {
                        DetailHeroHeader(
                            title = "Ops home",
                            overline = "Hub",
                            status = if (state.refreshing) "Refreshing" else "Live",
                            statusTone = if (state.refreshing) StatusTone.Attention else StatusTone.Positive,
                        )
                        Text(
                            "Browse venues, upcoming events, and jump into staff.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        DetailMetricRow {
                            DetailMetricTile("Venues", state.venues.size.toString(), StatusTone.Info)
                            DetailMetricTile("Events", state.events.size.toString(), StatusTone.Attention)
                            DetailMetricTile("Active", liveVenues.toString(), StatusTone.Positive)
                        }
                    }
                }
                item {
                    SearchField(q, viewModel::search, "Search venues and events")
                }
                item {
                    HubSectionHeader(
                        title = "Venues",
                        count = venues.size,
                        onViewAll = onAllVenues,
                    )
                }
                item {
                    val venueState = rememberCarouselState { venueCarouselCount }
                    HorizontalUncontainedCarousel(
                        state = venueState,
                        itemWidth = 220.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp),
                        itemSpacing = ConveneSpacing.md,
                        flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(venueState),
                    ) { index ->
                        val isCreateSlot = index == venueCarouselCount - 1
                        if (isCreateSlot) {
                            NewVenueCard(
                                enabled = canCreateVenue,
                                modifier = carouselPeekEffect(blur = false)
                                    .fillMaxHeight()
                                    .then(
                                        if (canCreateVenue) {
                                            Modifier.clickable { showCreateVenue = true }
                                        } else {
                                            Modifier
                                        },
                                    ),
                            )
                        } else {
                            val venue = venues[index]
                            VenueCard(
                                venue = venue,
                                modifier = carouselPeekEffect()
                                    .fillMaxHeight()
                                    .clickable { onVenue(venue.id) },
                            )
                        }
                    }
                }
                if (!canCreateVenue) {
                    item {
                        DetailCallout("Venue create/edit is limited to general admins.")
                    }
                }
                item {
                    HubSectionHeader(
                        title = "Upcoming events",
                        count = events.size,
                        onViewAll = onAllEvents,
                    )
                }
                item {
                    val eventState = rememberCarouselState { eventCarouselCount }
                    HorizontalUncontainedCarousel(
                        state = eventState,
                        itemWidth = 272.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp),
                        itemSpacing = ConveneSpacing.md,
                        flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(eventState),
                    ) { index ->
                        val isCreateSlot = index == eventCarouselCount - 1
                        if (isCreateSlot) {
                            NewEventCard(
                                enabled = canCreateEvent,
                                modifier = carouselPeekEffect(blur = false)
                                    .fillMaxHeight()
                                    .then(
                                        if (canCreateEvent) {
                                            Modifier.clickable { showCreateEvent = true }
                                        } else {
                                            Modifier
                                        },
                                    ),
                            )
                        } else {
                            val event = events[index]
                            EventCard(
                                item = event,
                                modifier = carouselPeekEffect()
                                    .fillMaxHeight()
                                    .clickable { onEvent(event.event.id) },
                            )
                        }
                    }
                }
                if (!canCreateEvent) {
                    item {
                        DetailCallout("Event create is limited to hall admins and general admins.")
                    }
                }
                if (venues.isEmpty() && events.isEmpty() && q.isNotBlank()) {
                    item { EmptyState("No venues or events match your search.") }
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
    if (showCreateEvent && canCreateEvent) {
        ConveneModalBottomSheet(onDismissRequest = { showCreateEvent = false }) {
            EventFormSheet(
                venues = state.venues,
                isSaving = state.saving,
                errorMessage = state.saveError,
                onSave = { draft ->
                    viewModel.createEvent(draft) { showCreateEvent = false }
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
