package com.ashapps.convene.ui.staff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.canStaffWrite
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.StaffAllotment
import com.ashapps.convene.data.model.StaffAllotmentCreate
import com.ashapps.convene.data.model.StaffAllotmentPatch
import com.ashapps.convene.data.model.StaffAssignment
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.StatusTargetType
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.remote.toApiTargetType
import com.ashapps.convene.data.remote.toStaffAssignment
import com.ashapps.convene.data.service.StaffAllotmentService
import com.ashapps.convene.data.service.StaffService
import com.ashapps.convene.data.service.VenueService
import com.ashapps.convene.di.ConveneSession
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
    val orgId: String? = null,
    val canWrite: Boolean = false,
    val loading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class StaffAssignmentsViewModel @Inject constructor(
    private val allotments: StaffAllotmentService,
    private val staff: StaffService,
    private val venues: VenueService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(StaffAssignmentsUiState())
    val state = _state.asStateFlow()

    private var target: StatusTarget? = null
    private var allotmentById: Map<UUID, StaffAllotment> = emptyMap()

    fun load(type: String, id: String) {
        target = StatusTarget(StatusTargetType.valueOf(type), UUID.fromString(id))
        refresh()
    }

    fun refresh() = target?.let { t ->
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                if (t.type.supportsHttpAllotments()) loadHttp(t) else loadLegacy(t)
            } catch (error: ApiException) {
                _state.update {
                    it.copy(loading = false, errorMessage = error.failure.userMessage)
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(loading = false, errorMessage = "Couldn’t load staff assignments.")
                }
            }
        }
    }

    fun save(assignment: StaffAssignment) = viewModelScope.launch {
        val t = target ?: return@launch
        _state.update { it.copy(errorMessage = null) }
            try {
            if (t.type.supportsHttpAllotments()) {
                val orgId = _state.value.orgId
                    ?: t.type.resolveOrgId(t.id)
                    ?: error("Missing org for this target")
                val title = assignment.role.trim()
                require(title.isNotEmpty()) { "Title is required" }
                val known = allotmentById[assignment.id]
                if (known != null) {
                    allotments.update(
                        known.id,
                        StaffAllotmentPatch(
                            userId = assignment.staffId.toString(),
                            title = title,
                            description = assignment.notes?.trim()?.ifBlank { null },
                            status = assignment.status,
                        ),
                    )
                } else {
                    allotments.create(
                        StaffAllotmentCreate(
                            orgId = orgId,
                            targetType = t.type.toApiTargetType(),
                            targetId = t.id,
                            userId = assignment.staffId.toString(),
                            title = title,
                            description = assignment.notes?.trim()?.ifBlank { null },
                            status = assignment.status,
                        ),
                    )
                }
            } else {
                staff.saveAssignment(assignment)
            }
            refresh()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t save assignment.") }
        }
    }

    fun delete(id: UUID) = viewModelScope.launch {
        val t = target ?: return@launch
        _state.update { it.copy(errorMessage = null) }
            try {
            if (t.type.supportsHttpAllotments()) allotments.delete(id) else staff.deleteAssignment(id)
            refresh()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t remove assignment.") }
        }
    }

    private suspend fun loadHttp(target: StatusTarget) {
        val orgId = target.type.resolveOrgId(target.id)
        val rows = allotments.listForTarget(target.type.toApiTargetType(), target.id)
        allotmentById = rows.associateBy { it.id }
        val members = buildMembers(orgId, rows)
        val user = session.currentUser.value
        _state.update {
            it.copy(
                assignments = rows.map { row -> row.toStaffAssignment() },
                members = members,
                orgId = orgId,
                canWrite = user?.canStaffWrite(orgId) == true,
                loading = false,
                errorMessage = null,
            )
        }
    }

    private suspend fun StatusTargetType.resolveOrgId(targetId: UUID): String? = when (this) {
        StatusTargetType.VENUE -> venues.fetchVenueDetail(targetId).venue.orgId
        StatusTargetType.EVENT -> OrgCatalog.bySlug[com.ashapps.convene.access.AccessRules.OrgSlug.Hall]
        StatusTargetType.POSTER -> OrgCatalog.bySlug[com.ashapps.convene.access.AccessRules.OrgSlug.Pr]
        StatusTargetType.TRANSPORT -> OrgCatalog.bySlug[com.ashapps.convene.access.AccessRules.OrgSlug.Transport]
        StatusTargetType.ACCOMMODATION_POOL,
        StatusTargetType.ACCOMMODATION_ROOM,
        -> OrgCatalog.bySlug[com.ashapps.convene.access.AccessRules.OrgSlug.Accommodation]
        else -> null
    }

    private fun StatusTargetType.supportsHttpAllotments(): Boolean = when (this) {
        StatusTargetType.VENUE,
        StatusTargetType.EVENT,
        StatusTargetType.POSTER,
        StatusTargetType.TRANSPORT,
        StatusTargetType.ACCOMMODATION_POOL,
        StatusTargetType.ACCOMMODATION_ROOM,
        -> true
        else -> false
    }

    private suspend fun loadLegacy(target: StatusTarget) {
        allotmentById = emptyMap()
        _state.update {
            it.copy(
                assignments = staff.assignments(target),
                members = staff.listMembers(),
                orgId = null,
                canWrite = true,
                loading = false,
                errorMessage = null,
            )
        }
    }

    private suspend fun buildMembers(
        orgId: String?,
        rows: List<StaffAllotment>,
    ): List<StaffMember> {
        val fromService = if (orgId != null) {
            allotments.assignableMembers(orgId)
        } else {
            emptyList()
        }.associateBy { it.id }.toMutableMap()

        for (row in rows) {
            val staffId = row.userId?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                ?: UUID.nameUUIDFromBytes(row.orgMemberId.toByteArray())
            if (staffId !in fromService) {
                fromService[staffId] = StaffMember(
                    id = staffId,
                    name = row.title.ifBlank { "Assigned staff" },
                    email = "",
                    category = StaffCategory.OTHER,
                )
            }
        }
        return fromService.values.sortedBy { it.name.lowercase() }
    }
}
