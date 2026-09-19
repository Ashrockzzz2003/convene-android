package com.ashapps.convene.ui.features

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.*
import com.ashapps.convene.data.service.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StaffUiState(val members: List<StaffMember> = emptyList(), val query: String = "", val loading: Boolean = true)
@HiltViewModel class StaffViewModel @Inject constructor(private val service: StaffService) : ViewModel() {
    private val _state = MutableStateFlow(StaffUiState()); val state: StateFlow<StaffUiState> = _state.asStateFlow()
    init { load() }
    fun search(query: String) { _state.update { it.copy(query = query) }; load() }
    fun load() = viewModelScope.launch { _state.update { it.copy(loading = true) }; _state.update { it.copy(members = service.listMembers(it.query), loading = false) } }
    fun save(member: StaffMember) = viewModelScope.launch { service.saveMember(member); load() }
    fun delete(id: java.util.UUID) = viewModelScope.launch { service.deleteMember(id); load() }
}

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

@HiltViewModel class EventEntriesViewModel @Inject constructor(private val service: EventService) : ViewModel() {
    private val _entries = MutableStateFlow<List<EventEntry>>(emptyList()); val entries = _entries.asStateFlow()
    private var eventId: java.util.UUID? = null
    fun load(id: java.util.UUID) { eventId = id; viewModelScope.launch { _entries.value = service.fetchEntries(id) } }
    fun add(draft: EventEntryDraft) = eventId?.let { id -> viewModelScope.launch { service.addAdHocEntry(id, draft, "Gate desk"); load(id) } }
    fun remove(entryId: java.util.UUID) = eventId?.let { id -> viewModelScope.launch { service.removeEntry(entryId, id); load(id) } }
}

@HiltViewModel class TransportViewModel @Inject constructor(private val service: TransportService) : ViewModel() {
    private val _tasks = MutableStateFlow<List<CabTask>>(emptyList()); val tasks = _tasks.asStateFlow()
    init { load() }
    fun load() = viewModelScope.launch { _tasks.value = service.fetchTransportTasks() }
    fun create(draft: CabRequestDraft) = viewModelScope.launch { service.submitCabRequest(draft); load() }
    fun assign(id: java.util.UUID, assignment: TransportFleetAssignment) = viewModelScope.launch { service.assignFleet(id, assignment); load() }
    fun complete(id: java.util.UUID) = viewModelScope.launch { service.completeRequest(id); load() }
    fun cancel(id: java.util.UUID) = viewModelScope.launch { service.cancelRequest(id, "Cancelled by transport desk"); load() }
}

data class StayUiState(val pools: List<AccommodationPool> = emptyList(), val myStay: SelfAccommodationStatus = SelfAccommodationStatus(SelfAccommodationState.NOT_REQUESTED))
@HiltViewModel class StayViewModel @Inject constructor(private val service: AccommodationService) : ViewModel() {
    private val _state = MutableStateFlow(StayUiState()); val state = _state.asStateFlow()
    init { viewModelScope.launch { _state.value = StayUiState(service.fetchPools(), service.fetchMyStatus()) } }
}

data class FinanceUiState(val procurements: List<FinanceProcurement> = emptyList(), val bills: List<FinanceBill> = emptyList())
@HiltViewModel class FinanceViewModel @Inject constructor(private val service: FinanceService) : ViewModel() {
    private val _state = MutableStateFlow(FinanceUiState()); val state = _state.asStateFlow()
    init { load() }
    fun load() = viewModelScope.launch { _state.value = FinanceUiState(service.fetchProcurements(), service.fetchBills()) }
    fun createBill(draft: BillDraft) = viewModelScope.launch { service.createBill(draft); load() }
}

@HiltViewModel class PostersViewModel @Inject constructor(private val service: PosterService) : ViewModel() {
    private val _posters = MutableStateFlow<List<Poster>>(emptyList()); val posters = _posters.asStateFlow()
    init { load() }
    fun load() = viewModelScope.launch { _posters.value = service.fetchPosters() }
    fun create(draft: PosterDraft) = viewModelScope.launch { service.createPoster(draft, "PR desk"); load() }
}

@HiltViewModel class NotifyViewModel @Inject constructor(private val service: NotifyService) : ViewModel() {
    private val _records = MutableStateFlow<List<SentNotificationRecord>>(emptyList()); val records = _records.asStateFlow()
    fun load(scope: NotificationScope) = viewModelScope.launch { _records.value = service.sentNotifications(scope) }
    fun send(draft: NotificationDraft, scope: NotificationScope) = viewModelScope.launch {
        service.send(draft, scope, "Convene desk"); _records.value = service.sentNotifications(scope)
    }
}
