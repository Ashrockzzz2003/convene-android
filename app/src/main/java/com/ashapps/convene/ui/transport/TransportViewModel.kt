package com.ashapps.convene.ui.transport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.access.AccessRules.Perm
import com.ashapps.convene.access.AccessRules.can
import com.ashapps.convene.access.AccessRules.canAllotTransport
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.CabRequestDraft
import com.ashapps.convene.data.model.CabTask
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.remote.OrgCatalog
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
    val tasks: List<CabTask> = emptyList(),
    val canRequest: Boolean = false,
    val canAllot: Boolean = false,
    val loading: Boolean = true,
    val errorMessage: String? = null,
    /** One-time password when desk create provisioned a new user. */
    val provisionalPassword: String? = null,
)

@HiltViewModel
class TransportViewModel @Inject constructor(
    private val service: TransportService,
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
            val orgId = OrgCatalog.bySlug.getValue(OrgSlug.Transport)
            val user = session.currentUser.value
            val list = service.fetchTransportTasks()
            _state.update {
                it.copy(
                    tasks = list,
                    canRequest = user?.can(Perm.TRANSPORT_REQUEST, orgId) == true,
                    canAllot = user?.canAllotTransport(orgId) == true,
                    loading = false,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update {
                it.copy(loading = false, errorMessage = error.failure.userMessage)
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(loading = false, errorMessage = "Couldn’t load transport requests.")
            }
        }
    }

    fun create(draft: CabRequestDraft) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null, provisionalPassword = null) }
        try {
            val result = service.submitCabRequest(draft)
            _state.update { it.copy(provisionalPassword = result.provisionalPassword) }
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t create cab request.") }
        }
    }

    fun createAndAllot(draft: CabRequestDraft, assignment: TransportFleetAssignment) =
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null, provisionalPassword = null) }
            try {
                val result = service.createAndAllot(draft, assignment)
                _state.update { it.copy(provisionalPassword = result.provisionalPassword) }
                load()
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t create and allot cab.") }
            }
        }

    fun dismissProvisionalPassword() {
        _state.update { it.copy(provisionalPassword = null) }
    }

    fun assign(id: UUID, assignment: TransportFleetAssignment) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.assignFleet(id, assignment)
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t allot fleet.") }
        }
    }

    fun clearAllotment(id: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.clearAllotment(id)
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t clear allotment.") }
        }
    }

    fun complete(id: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.completeRequest(id)
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t complete request.") }
        }
    }

    fun cancel(id: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.cancelRequest(id, "Cancelled by transport desk")
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t cancel request.") }
        }
    }

    fun reopenAsNew(id: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.reopenAsNew(id)
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t re-open request.") }
        }
    }

    fun reopenAsAllotted(id: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.reopenAsAllotted(id)
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(errorMessage = error.message) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t restore allotment.") }
        }
    }
}
