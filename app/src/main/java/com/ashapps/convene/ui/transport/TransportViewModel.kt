package com.ashapps.convene.ui.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.access.AccessRules.Perm
import com.ashapps.convene.access.AccessRules.can
import com.ashapps.convene.access.AccessRules.canAllotTransport
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.CabRequestDraft
import com.ashapps.convene.data.model.CabType
import com.ashapps.convene.data.model.LegSchedule
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.data.service.TransportService
import com.ashapps.convene.di.ConveneSession
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransportUiState(
    val requests: List<CabRequest> = emptyList(),
    val canRequest: Boolean = false,
    val canAllot: Boolean = false,
    val loading: Boolean = true,
    val errorMessage: String? = null,
    /** One-time password when desk create provisioned a new user. */
    val provisionalPassword: String? = null,
    /** Requests with a mutation in flight. */
    val busyIds: Set<UUID> = emptySet(),
    val creating: Boolean = false,
    /** Short confirmation for a snackbar; cleared via [TransportViewModel.consumeNotice]. */
    val notice: String? = null,
    val directoryGuests: List<StaffMember> = emptyList(),
)

@HiltViewModel
class TransportViewModel @Inject constructor(
    private val service: TransportService,
    private val staffService: StaffService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(TransportUiState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true, errorMessage = null) }
        try {
            refresh()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _state.update {
                it.copy(loading = false, errorMessage = error.userMessage("Couldn’t load transport requests."))
            }
        }
    }

    private suspend fun refresh() {
        val orgId = OrgCatalog.bySlug.getValue(OrgSlug.Transport)
        val user = session.currentUser.value
        val list = service.fetchRequests()
        val guests = runCatching {
            staffService.listMembers().filter { it.isDirectoryGuest }
        }.getOrDefault(_state.value.directoryGuests)
        _state.update {
            it.copy(
                requests = list,
                directoryGuests = guests,
                canRequest = user?.can(Perm.TRANSPORT_REQUEST, orgId) == true,
                canAllot = user?.canAllotTransport(orgId) == true,
                loading = false,
            )
        }
    }

    fun create(draft: CabRequestDraft, onCreated: (UUID) -> Unit = {}) = viewModelScope.launch {
        _state.update { it.copy(creating = true, errorMessage = null, provisionalPassword = null) }
        try {
            val result = service.create(draft)
            _state.update {
                it.copy(
                    creating = false,
                    provisionalPassword = result.provisionalPassword,
                    notice = "${draft.guestName} added",
                )
            }
            refresh()
            onCreated(result.requestId)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _state.update {
                it.copy(creating = false, errorMessage = error.userMessage("Couldn’t create the request."))
            }
        }
    }

    fun dismissProvisionalPassword() {
        _state.update { it.copy(provisionalPassword = null) }
    }

    fun consumeNotice() {
        _state.update { it.copy(notice = null) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun allot(
        id: UUID,
        leg: TransportLeg,
        cabType: CabType,
        fleet: TransportFleetAssignment,
        onDone: () -> Unit = {},
    ) = mutate(id, "${fleet.driverName} assigned to the ${leg.noun()}", "Couldn’t assign the cab.", onDone) {
        service.allot(id, leg, cabType, fleet)
    }

    fun unallot(id: UUID, leg: TransportLeg) =
        mutate(id, "Cab removed — ${leg.noun()} needs a cab again", "Couldn’t remove the cab.") {
            service.unallot(id, leg)
        }

    fun complete(id: UUID, leg: TransportLeg, distanceKm: Double, onDone: () -> Unit = {}) =
        mutate(id, "${leg.noun().replaceFirstChar { it.uppercase() }} completed", "Couldn’t complete the trip.", onDone) {
            service.complete(id, leg, distanceKm)
        }

    fun cancel(id: UUID, leg: TransportLeg, reason: String, onDone: () -> Unit = {}) =
        mutate(id, "${leg.noun().replaceFirstChar { it.uppercase() }} cancelled", "Couldn’t cancel the trip.", onDone) {
            service.cancel(id, leg, reason)
        }

    fun reopen(id: UUID, leg: TransportLeg, keepCab: Boolean) =
        mutate(id, "${leg.noun().replaceFirstChar { it.uppercase() }} reopened", "Couldn’t reopen the trip.") {
            service.reopen(id, leg, keepCab)
        }

    fun schedule(id: UUID, leg: TransportLeg, schedule: LegSchedule, onDone: () -> Unit = {}) =
        mutate(id, "${leg.noun().replaceFirstChar { it.uppercase() }} scheduled", "Couldn’t schedule the trip.", onDone) {
            service.schedule(id, leg, schedule)
        }

    private fun mutate(
        id: UUID,
        success: String,
        failure: String,
        onDone: () -> Unit = {},
        block: suspend () -> Unit,
    ) = viewModelScope.launch {
        if (id in _state.value.busyIds) return@launch
        _state.update { it.copy(busyIds = it.busyIds + id, errorMessage = null) }
        try {
            block()
            refresh()
            _state.update { it.copy(busyIds = it.busyIds - id, notice = success) }
            onDone()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _state.update {
                it.copy(busyIds = it.busyIds - id, errorMessage = error.userMessage(failure))
            }
        }
    }

    private fun Exception.userMessage(fallback: String): String = when (this) {
        is ApiException -> failure.userMessage
        is IllegalArgumentException -> message ?: fallback
        else -> fallback
    }
}
