package com.ashapps.convene.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.service.StaffService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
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
    fun delete(id: UUID) = viewModelScope.launch { service.deleteMember(id); load() }
}
