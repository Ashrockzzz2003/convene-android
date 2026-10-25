package com.ashapps.convene.ui.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.EventDraft
import com.ashapps.convene.data.model.EventSpeakerDraft
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueDraft
import com.ashapps.convene.data.service.EventService
import com.ashapps.convene.data.service.VenueService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HubUiState(
    val venues: List<Venue> = emptyList(),
    val events: List<HubEventItem> = emptyList(),
    val query: String = "",
    val includeHidden: Boolean = false,
    val snackbar: String? = null,
    val refreshing: Boolean = true,
    val saving: Boolean = false,
    val saveError: String? = null,
)

@HiltViewModel
class HubViewModel @Inject constructor(
    private val venues: VenueService,
    private val events: EventService,
) : ViewModel() {
    private val _state = MutableStateFlow(HubUiState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun search(query: String) = _state.update { it.copy(query = query) }

    fun setIncludeHidden(includeHidden: Boolean) {
        _state.update { it.copy(includeHidden = includeHidden) }
        load()
    }

    fun dismissSnackbar() = _state.update { it.copy(snackbar = null) }

    fun load() = viewModelScope.launch {
        val hidden = _state.value.includeHidden
        _state.update { it.copy(refreshing = true, saveError = null) }
        try {
            _state.update {
                it.copy(
                    venues = venues.fetchVenues(includeHidden = hidden),
                    events = events.fetchEvents(),
                    refreshing = false,
                )
            }
        } catch (error: ApiException) {
            _state.update { it.copy(refreshing = false, saveError = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(refreshing = false) }
        }
    }

    fun createVenue(draft: VenueDraft, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(saving = true, saveError = null) }
        try {
            venues.createVenue(draft)
            load()
            onSuccess()
        } catch (error: ApiException) {
            _state.update { it.copy(saveError = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(saveError = "Couldn’t create venue. Try again.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    fun createEvent(draft: EventDraft, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(saving = true, saveError = null) }
        try {
            events.createEvent(draft)
            load()
            onSuccess()
        } catch (error: ApiException) {
            _state.update { it.copy(saveError = error.failure.userMessage) }
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(saveError = error.message) }
        } catch (_: Exception) {
            _state.update { it.copy(saveError = "Couldn’t create event. Try again.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    fun updateEvent(id: UUID, draft: EventDraft, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(saving = true, saveError = null) }
        try {
            events.updateEvent(id, draft)
            load()
            refreshEvent(id)
            onSuccess()
        } catch (error: ApiException) {
            _state.update { it.copy(saveError = error.failure.userMessage) }
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(saveError = error.message) }
        } catch (_: Exception) {
            _state.update { it.copy(saveError = "Couldn’t update event. Try again.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    fun deleteEvent(id: UUID, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(saving = true, saveError = null) }
        try {
            events.deleteEvent(id)
            _state.update { state ->
                state.copy(events = state.events.filterNot { it.event.id == id })
            }
            onSuccess()
        } catch (error: ApiException) {
            _state.update { it.copy(saveError = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(saveError = "Couldn’t delete event. Try again.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    fun addSpeaker(eventId: UUID, draft: EventSpeakerDraft, onSuccess: () -> Unit = {}) =
        viewModelScope.launch {
            _state.update { it.copy(saving = true, saveError = null) }
            try {
                events.addSpeaker(eventId, draft)
                refreshEvent(eventId)
                onSuccess()
            } catch (error: ApiException) {
                _state.update { it.copy(saveError = error.failure.userMessage) }
            } catch (error: IllegalArgumentException) {
                _state.update { it.copy(saveError = error.message) }
            } catch (_: Exception) {
                _state.update { it.copy(saveError = "Couldn’t add speaker. Try again.") }
            } finally {
                _state.update { it.copy(saving = false) }
            }
        }

    fun updateSpeaker(
        eventId: UUID,
        speakerId: UUID,
        draft: EventSpeakerDraft,
        onSuccess: () -> Unit = {},
    ) = viewModelScope.launch {
        _state.update { it.copy(saving = true, saveError = null) }
        try {
            events.updateSpeaker(eventId, speakerId, draft)
            refreshEvent(eventId)
            onSuccess()
        } catch (error: ApiException) {
            _state.update { it.copy(saveError = error.failure.userMessage) }
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(saveError = error.message) }
        } catch (_: Exception) {
            _state.update { it.copy(saveError = "Couldn’t update speaker. Try again.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    fun removeSpeaker(eventId: UUID, speakerId: UUID, onSuccess: () -> Unit = {}) =
        viewModelScope.launch {
            _state.update { it.copy(saving = true, saveError = null) }
            try {
                events.removeSpeaker(eventId, speakerId)
                refreshEvent(eventId)
                onSuccess()
            } catch (error: ApiException) {
                _state.update { it.copy(saveError = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(saveError = "Couldn’t remove speaker. Try again.") }
            } finally {
                _state.update { it.copy(saving = false) }
            }
        }

    fun hideVenue(id: UUID, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(saving = true, saveError = null) }
        try {
            venues.hideVenue(id)
            load()
            _state.update { it.copy(snackbar = "Venue hidden") }
            onSuccess()
        } catch (error: ApiException) {
            _state.update { it.copy(saveError = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(saveError = "Couldn’t hide venue.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    fun showVenue(id: UUID, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(saving = true, saveError = null) }
        try {
            venues.showVenue(id)
            load()
            _state.update { it.copy(snackbar = "Venue shown on Hub") }
            onSuccess()
        } catch (error: ApiException) {
            _state.update { it.copy(saveError = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(saveError = "Couldn’t show venue.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    fun updateVenue(id: UUID, draft: VenueDraft, onSuccess: () -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(saving = true, saveError = null) }
        try {
            venues.updateVenue(id, draft)
            load()
            onSuccess()
        } catch (error: ApiException) {
            _state.update { it.copy(saveError = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(saveError = "Couldn’t update venue. Try again.") }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }

    /** Load event detail (includes speakers/logistics) into hub state. */
    fun refreshEvent(id: UUID) = viewModelScope.launch {
        try {
            val item = events.fetchEvent(id)
            _state.update { state ->
                val without = state.events.filterNot { it.event.id == id }
                state.copy(events = without + item)
            }
        } catch (_: Exception) {
            // Keep list snapshot; detail can still render without speakers.
        }
    }
}
