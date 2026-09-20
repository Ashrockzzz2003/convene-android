package com.ashapps.convene.ui.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.*
import com.ashapps.convene.data.service.TransportService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel class TransportViewModel @Inject constructor(private val service: TransportService) : ViewModel() {
    private val _tasks = MutableStateFlow<List<CabTask>>(emptyList()); val tasks = _tasks.asStateFlow()
    init { load() }
    fun load() = viewModelScope.launch { _tasks.value = service.fetchTransportTasks() }
    fun create(draft: CabRequestDraft) = viewModelScope.launch { service.submitCabRequest(draft); load() }
    fun createAndAllot(draft: CabRequestDraft, assignment: TransportFleetAssignment) =
        viewModelScope.launch { service.createAndAllot(draft, assignment); load() }
    fun assign(id: UUID, assignment: TransportFleetAssignment) = viewModelScope.launch { service.assignFleet(id, assignment); load() }
    fun complete(id: UUID) = viewModelScope.launch { service.completeRequest(id); load() }
    fun cancel(id: UUID) = viewModelScope.launch { service.cancelRequest(id, "Cancelled by transport desk"); load() }
}
