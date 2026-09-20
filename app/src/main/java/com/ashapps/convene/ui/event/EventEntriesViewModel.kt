package com.ashapps.convene.ui.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.*
import com.ashapps.convene.data.service.EventService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel class EventEntriesViewModel @Inject constructor(private val service: EventService) : ViewModel() {
    private val _entries = MutableStateFlow<List<EventEntry>>(emptyList()); val entries = _entries.asStateFlow()
    private val _roster = MutableStateFlow<List<RegisteredAttendee>>(emptyList()); val roster = _roster.asStateFlow()
    private var eventId: UUID? = null
    fun load(id: UUID) {
        eventId = id
        viewModelScope.launch {
            _entries.value = service.fetchEntries(id)
            _roster.value = service.fetchRegisteredAttendees(id)
        }
    }
    fun add(draft: EventEntryDraft) = eventId?.let { id -> viewModelScope.launch { service.addAdHocEntry(id, draft, "Gate desk"); load(id) } }
    fun addRegistered(attendeeIds: List<UUID>, gateNote: String? = null) = eventId?.let { id ->
        viewModelScope.launch { service.addRegisteredEntries(id, attendeeIds, gateNote, "Gate desk"); load(id) }
    }
    fun update(entryId: UUID, draft: EventEntryDraft) = eventId?.let { id ->
        viewModelScope.launch { service.updateEntry(entryId, id, draft); load(id) }
    }
    fun remove(entryId: UUID) = eventId?.let { id -> viewModelScope.launch { service.removeEntry(entryId, id); load(id) } }
}
