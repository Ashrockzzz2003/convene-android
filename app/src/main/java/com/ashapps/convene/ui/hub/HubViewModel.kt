package com.ashapps.convene.ui.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.*
import com.ashapps.convene.data.service.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HubUiState(val venues: List<Venue> = emptyList(), val events: List<HubEventItem> = emptyList(), val query: String = "", val refreshing: Boolean = true)
@HiltViewModel class HubViewModel @Inject constructor(private val venues: VenueService, private val events: EventService) : ViewModel() {
    private val _state = MutableStateFlow(HubUiState()); val state = _state.asStateFlow()
    init { load() }
    fun search(query: String) = _state.update { it.copy(query = query) }
    fun load() = viewModelScope.launch {
        _state.update { it.copy(refreshing = true) }
        _state.update { it.copy(venues = venues.fetchVenues(), events = events.fetchEvents(), refreshing = false) }
    }
}
