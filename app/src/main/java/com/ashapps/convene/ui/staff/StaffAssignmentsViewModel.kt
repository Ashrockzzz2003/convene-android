package com.ashapps.convene.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.data.model.StaffAssignment
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.StatusTargetType
import com.ashapps.convene.data.service.StaffService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StaffAssignmentsUiState(
    val assignments: List<StaffAssignment> = emptyList(),
    val members: List<StaffMember> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel class StaffAssignmentsViewModel @Inject constructor(private val service: StaffService) : ViewModel() {
    private val _state = MutableStateFlow(StaffAssignmentsUiState()); val state = _state.asStateFlow()
    private var target: StatusTarget? = null
    fun load(type: String, id: String) {
        target = StatusTarget(StatusTargetType.valueOf(type), UUID.fromString(id))
        refresh()
    }
    fun refresh() = target?.let { t ->
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            _state.update {
                it.copy(
                    assignments = service.assignments(t),
                    members = service.listMembers(),
                    loading = false,
                )
            }
        }
    }
    fun save(assignment: StaffAssignment) = viewModelScope.launch { service.saveAssignment(assignment); refresh() }
    fun delete(id: UUID) = viewModelScope.launch { service.deleteAssignment(id); refresh() }
}
