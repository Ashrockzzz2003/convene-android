package com.ashapps.convene.ui.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.EventEntry
import com.ashapps.convene.data.model.EventEntryDraft
import com.ashapps.convene.data.model.RegisteredAttendee
import com.ashapps.convene.data.service.EventService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class EventEntriesViewModel @Inject constructor(
    private val service: EventService,
) : ViewModel() {
    private val _entries = MutableStateFlow<List<EventEntry>>(emptyList())
    val entries = _entries.asStateFlow()
    private val _roster = MutableStateFlow<List<RegisteredAttendee>>(emptyList())
    val roster = _roster.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()
    private var eventId: UUID? = null

    fun load(id: UUID): Job {
        eventId = id
        return viewModelScope.launch {
            _errorMessage.value = null
            try {
                _entries.value = service.fetchEntries(id)
                _roster.value = service.fetchRegisteredAttendees(id)
            } catch (error: ApiException) {
                _errorMessage.value = error.failure.userMessage
            } catch (_: Exception) {
                _errorMessage.value = "Couldn’t load gate entries."
            }
        }
    }

    fun add(draft: EventEntryDraft) = eventId?.let { id ->
        viewModelScope.launch {
            try {
                service.addAdHocEntry(id, draft, "Gate desk")
                load(id)
            } catch (error: ApiException) {
                _errorMessage.value = error.failure.userMessage
            } catch (error: IllegalArgumentException) {
                _errorMessage.value = error.message
            } catch (_: Exception) {
                _errorMessage.value = "Couldn’t add walk-in entry."
            }
        }
    }

    fun registerAttendee(name: String, email: String, organization: String?) = eventId?.let { id ->
        viewModelScope.launch {
            try {
                val attendee = service.createRegistration(id, name, email, organization)
                service.addRegisteredEntries(id, listOf(attendee.id), gateNote = null, enteredBy = "Gate desk")
                load(id)
            } catch (error: ApiException) {
                _errorMessage.value = error.failure.userMessage
            } catch (error: IllegalArgumentException) {
                _errorMessage.value = error.message
            } catch (error: IllegalStateException) {
                _errorMessage.value = error.message
            } catch (_: Exception) {
                _errorMessage.value = "Couldn’t add attendee."
            }
        }
    }

    fun addRegistered(attendeeIds: List<UUID>, gateNote: String? = null) = eventId?.let { id ->
        viewModelScope.launch {
            try {
                service.addRegisteredEntries(id, attendeeIds, gateNote, "Gate desk")
                load(id)
            } catch (error: ApiException) {
                _errorMessage.value = error.failure.userMessage
            } catch (error: IllegalStateException) {
                _errorMessage.value = error.message
            } catch (_: Exception) {
                _errorMessage.value = "Couldn’t check in registrants."
            }
        }
    }

    fun update(entryId: UUID, draft: EventEntryDraft) = eventId?.let { id ->
        viewModelScope.launch {
            try {
                service.updateEntry(entryId, id, draft)
                load(id)
            } catch (error: ApiException) {
                _errorMessage.value = error.failure.userMessage
            } catch (_: Exception) {
                _errorMessage.value = "Couldn’t update entry."
            }
        }
    }

    fun remove(entryId: UUID) = eventId?.let { id ->
        viewModelScope.launch {
            try {
                service.removeEntry(entryId, id)
                load(id)
            } catch (error: ApiException) {
                _errorMessage.value = error.failure.userMessage
            } catch (_: Exception) {
                _errorMessage.value = "Couldn’t remove entry."
            }
        }
    }
}
