@file:OptIn(ExperimentalMaterial3Api::class)

package com.ashapps.convene.ui.hub

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ModalBottomSheet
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
import com.ashapps.convene.ui.components.ConvenePullRefresh
import com.ashapps.convene.ui.components.ConveneRootScaffold
import com.ashapps.convene.ui.components.EmptyState
import com.ashapps.convene.ui.components.SearchField
import com.ashapps.convene.ui.components.SectionHeader
import com.ashapps.convene.ui.components.carouselPeekEffect
import com.ashapps.convene.ui.theme.ConveneSpacing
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
    viewModel: HubViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    val q = state.query
    val venues = state.venues.filter { q.isBlank() || it.name.contains(q, true) }
    val events = state.events.filter {
        q.isBlank() || it.event.name.contains(q, true) || it.venueName.contains(q, true)
    }
    val venueCarouselCount = venues.size + if (canCreateVenue) 1 else 0
    ConveneRootScaffold(
        title = "Hub",
        subtitle = "Venues & events",
        actions = {
            IconButton(onStaff) { Icon(Icons.Default.People, "Staff directory") }
            IconButton(onAccount) { Icon(Icons.Default.Person, "Account") }
        },
    ) { padding ->
        ConvenePullRefresh(state.refreshing, viewModel::load, Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                contentPadding = PaddingValues(ConveneSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { SearchField(q, viewModel::search, "Search venues and events") }
                item { SectionHeader("Venues", venues.size, onAllVenues) }
                if (venueCarouselCount > 0) {
                    item {
                        val venueState = rememberCarouselState { venueCarouselCount }
                        HorizontalUncontainedCarousel(
                            state = venueState,
                            itemWidth = 208.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            itemSpacing = 16.dp,
                            flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(venueState),
                        ) { index ->
                            val isCreateSlot = canCreateVenue && index == venueCarouselCount - 1
                            if (isCreateSlot) {
                                NewVenueCard(
                                    modifier = carouselPeekEffect(blur = false)
                                        .fillMaxHeight()
                                        .clickable { showCreate = true },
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
                }
                item { SectionHeader("Upcoming Events", events.size, onAllEvents) }
                if (events.isNotEmpty()) {
                    item {
                        val eventState = rememberCarouselState { events.size }
                        HorizontalUncontainedCarousel(
                            state = eventState,
                            itemWidth = 260.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(156.dp),
                            itemSpacing = 16.dp,
                            flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(eventState),
                        ) { index ->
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
                if (venues.isEmpty() && events.isEmpty() && !canCreateVenue) {
                    item { EmptyState("No venues or events match your search.") }
                }
            }
        }
    }
    if (showCreate) {
        ModalBottomSheet(onDismissRequest = { showCreate = false }) {
            VenueFormSheet(
                isSaving = state.saving,
                errorMessage = state.saveError,
                onSave = { draft ->
                    viewModel.createVenue(draft) { showCreate = false }
                },
            )
        }
    }
}
