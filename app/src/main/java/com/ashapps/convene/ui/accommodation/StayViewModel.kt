package com.ashapps.convene.ui.accommodation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.*
import com.ashapps.convene.data.service.AccommodationService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StayUiState(
    val pools: List<AccommodationPool> = emptyList(),
    val myStay: SelfAccommodationStatus = SelfAccommodationStatus(SelfAccommodationState.NOT_REQUESTED),
)

@HiltViewModel class StayViewModel @Inject constructor(private val service: AccommodationService) : ViewModel() {
    private val _state = MutableStateFlow(StayUiState()); val state = _state.asStateFlow()
    init { refresh() }
    fun refresh() = viewModelScope.launch { _state.value = StayUiState(service.fetchPools(), service.fetchMyStatus()) }
    fun requestStay() = viewModelScope.launch { service.requestStay(); refresh() }
    fun saveRoom(poolId: UUID, room: AccommodationRoom) = viewModelScope.launch { service.saveRoom(poolId, room); refresh() }
    fun saveRoomDraft(poolId: UUID, draft: AccommodationRoomDraft, existingId: UUID? = null) = viewModelScope.launch {
        service.saveRoom(
            poolId,
            AccommodationRoom(
                id = existingId ?: UUID.randomUUID(),
                number = draft.number.trim(),
                floor = draft.floor.trim(),
                type = draft.type,
                capacity = draft.capacity.coerceAtLeast(1),
                notes = draft.notes.trim(),
            ),
        )
        refresh()
    }
    fun deleteRoom(poolId: UUID, roomId: UUID) = viewModelScope.launch { service.deleteRoom(poolId, roomId); refresh() }
    fun assignGuest(poolId: UUID, roomId: UUID, guest: AccommodationGuest, notes: String? = null) =
        viewModelScope.launch { service.assignGuest(poolId, roomId, guest, notes); refresh() }
    fun unassign(poolId: UUID, roomId: UUID, allotmentId: UUID) =
        viewModelScope.launch { service.unassign(poolId, roomId, allotmentId); refresh() }
}
