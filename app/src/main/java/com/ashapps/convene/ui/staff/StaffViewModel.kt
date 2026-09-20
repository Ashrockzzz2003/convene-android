package com.ashapps.convene.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.canStaffWriteAnywhere
import com.ashapps.convene.access.AccessRules.isGeneral
import com.ashapps.convene.access.AccessRules.isSuper
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.di.ConveneSession
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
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
        val user = session.currentUser.value
        val canWrite = user?.canStaffWriteAnywhere() == true
        val canCreateGeneralAdmin = user?.isSuper() == true
        val canAssignOrgAdmin = user?.isSuper() == true || user?.isGeneral() == true
        try {
            _state.update {
                it.copy(
                    members = service.listMembers(it.query),
                    canWrite = canWrite,
                    canCreateGeneralAdmin = canCreateGeneralAdmin,
                    canAssignOrgAdmin = canAssignOrgAdmin,
                    loading = false,
                )
            }
        } catch (error: ApiException) {
            _state.update {
                it.copy(
                    canWrite = canWrite,
                    canCreateGeneralAdmin = canCreateGeneralAdmin,
                    canAssignOrgAdmin = canAssignOrgAdmin,
                    loading = false,
                    errorMessage = error.failure.userMessage,
                )
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    canWrite = canWrite,
                    canCreateGeneralAdmin = canCreateGeneralAdmin,
                    canAssignOrgAdmin = canAssignOrgAdmin,
                    loading = false,
                    errorMessage = "Couldn’t load staff directory.",
                )
            }
        }
    }

    fun save(member: StaffMember) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.saveMember(member)
            load()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t save staff member.") }
        }
    }

    fun delete(id: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            service.deleteMember(id)
            load()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t remove staff member.") }
        }
    }
}
