package com.ashapps.convene.ui.accommodation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.AccommodationPoolDraft
import com.ashapps.convene.data.model.AccommodationRoomDraft
import com.ashapps.convene.data.model.BedAllotDraft
import com.ashapps.convene.data.service.AccommodationService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StayUiState(
    val pools: List<AccommodationPool> = emptyList(),
    val loading: Boolean = true,
    val errorMessage: String? = null,
    val provisionalPassword: String? = null,
)

@HiltViewModel
class StayViewModel @Inject constructor(
    private val service: AccommodationService,
) : ViewModel() {
    private val _state = MutableStateFlow(StayUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, errorMessage = null) }
        try {
            _state.update {
                it.copy(
                    pools = service.fetchPools(),
                    loading = false,
                )
            }
        } catch (error: ApiException) {
            _state.update {
                it.copy(loading = false, errorMessage = error.failure.userMessage)
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(loading = false, errorMessage = "Couldn’t load accommodation.")
            }
        }
    }

    fun updatePool(id: UUID, draft: AccommodationPoolDraft, onDone: () -> Unit = {}) =
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null) }
            try {
                service.updatePool(id, draft)
                refresh()
                onDone()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t update pool.") }
            }
        }

    fun deletePool(id: UUID, onDone: () -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.deletePool(id)
            refresh()
            onDone()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t delete pool.") }
        }
    }

    fun createPool(draft: AccommodationPoolDraft) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.createPool(draft)
            refresh()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t create pool.") }
        }
    }

    fun moveRoom(poolId: UUID, roomId: UUID, destinationPoolId: UUID, onDone: () -> Unit = {}) =
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null) }
            try {
                service.moveRoom(poolId, roomId, destinationPoolId)
                refresh()
                onDone()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t move room.") }
            }
        }

    fun saveRoomDraft(poolId: UUID, draft: AccommodationRoomDraft, existingId: UUID? = null) =
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null) }
            try {
                if (existingId == null) {
                    service.createRoom(poolId, draft)
                } else {
                    service.updateRoom(poolId, existingId, draft)
                }
                refresh()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t save room.") }
            }
        }

    fun deleteRoom(poolId: UUID, roomId: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.deleteRoom(poolId, roomId)
            refresh()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t delete room.") }
        }
    }

    fun assignGuest(poolId: UUID, roomId: UUID, draft: BedAllotDraft) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null, provisionalPassword = null) }
        try {
            val result = service.assignGuest(poolId, roomId, draft)
            _state.update { it.copy(provisionalPassword = result.provisionalPassword) }
            refresh()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(errorMessage = error.message) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t assign guest.") }
        }
    }

    fun unassign(poolId: UUID, roomId: UUID, allotmentId: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.unassign(poolId, roomId, allotmentId)
            refresh()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t remove guest.") }
        }
    }

    fun dismissProvisionalPassword() {
        _state.update { it.copy(provisionalPassword = null) }
    }
}
