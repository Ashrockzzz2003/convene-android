package com.ashapps.convene.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.canStaffWriteAnywhere
import com.ashapps.convene.access.AccessRules.isGeneral
import com.ashapps.convene.access.AccessRules.isSuper
import com.ashapps.convene.access.AccessRules.staffWritableVerticals
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.di.ConveneSession
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StaffUiState(
    val members: List<StaffMember> = emptyList(),
    val query: String = "",
    val loading: Boolean = true,
    val canWrite: Boolean = false,
    val canCreateGeneralAdmin: Boolean = false,
    val canAssignOrgAdmin: Boolean = false,
    /** Verticals the signed-in user may attach/detach on staff forms. */
    val writableVerticals: Set<Vertical> = emptySet(),
    val provisionalPassword: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class StaffViewModel @Inject constructor(
    private val service: StaffService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(StaffUiState())
    val state: StateFlow<StaffUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun search(query: String) {
        _state.update { it.copy(query = query) }
        load()
    }

    fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true, errorMessage = null) }
        val caps = sessionCaps()
        try {
            val parsed = parseDirectoryQuery(_state.value.query)
            val listed = service.listMembers(
                query = parsed.text.ifBlank { null },
                category = parsed.type,
                orgId = parsed.org?.let { OrgCatalog.orgIdFor(it) },
            ).filter { parsed.role == null || it.conferenceRole == parsed.role }
            _state.update {
                it.copy(
                    members = listed,
                    canWrite = caps.canWrite,
                    canCreateGeneralAdmin = caps.canCreateGeneralAdmin,
                    canAssignOrgAdmin = caps.canAssignOrgAdmin,
                    writableVerticals = caps.writableVerticals,
                    loading = false,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update {
                it.copy(
                    canWrite = caps.canWrite,
                    canCreateGeneralAdmin = caps.canCreateGeneralAdmin,
                    canAssignOrgAdmin = caps.canAssignOrgAdmin,
                    writableVerticals = caps.writableVerticals,
                    loading = false,
                    errorMessage = error.failure.userMessage,
                )
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    canWrite = caps.canWrite,
                    canCreateGeneralAdmin = caps.canCreateGeneralAdmin,
                    canAssignOrgAdmin = caps.canAssignOrgAdmin,
                    writableVerticals = caps.writableVerticals,
                    loading = false,
                    errorMessage = "Couldn’t load staff directory.",
                )
            }
        }
    }

    fun save(member: StaffMember) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null, provisionalPassword = null) }
        try {
            val result = service.saveMember(member)
            _state.update { it.copy(provisionalPassword = result.provisionalPassword) }
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t save staff member.") }
        }
    }

    fun dismissProvisionalPassword() {
        _state.update { it.copy(provisionalPassword = null) }
    }

    fun delete(id: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.deleteMember(id)
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t remove staff member.") }
        }
    }

    private data class SessionCaps(
        val canWrite: Boolean,
        val canCreateGeneralAdmin: Boolean,
        val canAssignOrgAdmin: Boolean,
        val writableVerticals: Set<Vertical>,
    )

    private fun sessionCaps(): SessionCaps {
        val user = session.currentUser.value
        return SessionCaps(
            canWrite = user?.canStaffWriteAnywhere() == true,
            canCreateGeneralAdmin = user?.isSuper() == true,
            canAssignOrgAdmin = user?.isSuper() == true || user?.isGeneral() == true,
            writableVerticals = user?.staffWritableVerticals().orEmpty(),
        )
    }
}
