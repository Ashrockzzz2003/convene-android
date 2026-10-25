package com.ashapps.convene.ui.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules.canStaffWrite
import com.ashapps.convene.access.AccessRules.canStatusWrite
import com.ashapps.convene.access.AccessRules.isGeneral
import com.ashapps.convene.access.AccessRules.isSuper
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.StatusCategory
import com.ashapps.convene.data.model.StatusSource
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.StatusTargetType
import com.ashapps.convene.data.model.StatusUpdateEntry
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.service.StatusUpdateService
import com.ashapps.convene.data.service.VenueService
import com.ashapps.convene.di.ConveneSession
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StatusTimelineUiState(
    val entries: List<StatusUpdateEntry> = emptyList(),
    val orgId: String? = null,
    val canWrite: Boolean = false,
    val loading: Boolean = true,
    val errorMessage: String? = null,
)

@HiltViewModel
class StatusTimelineViewModel @Inject constructor(
    private val service: StatusUpdateService,
    private val venues: VenueService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(StatusTimelineUiState())
    val state = _state.asStateFlow()
    private var target: StatusTarget? = null

    fun load(type: String, id: String) {
        target = StatusTarget(StatusTargetType.valueOf(type), UUID.fromString(id))
        refresh()
    }

    fun refresh() = target?.let { t ->
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val orgId = resolveOrgId(t)
                val user = session.currentUser.value
                _state.update {
                    it.copy(
                        entries = service.list(t),
                        orgId = orgId,
                        canWrite = user?.canStatusWrite(orgId) == true,
                        loading = false,
                    )
                }
            } catch (error: ApiException) {
                _state.update {
                    it.copy(loading = false, errorMessage = error.failure.userMessage)
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(loading = false, errorMessage = "Couldn’t load status updates.")
                }
            }
        }
    }

    fun create(message: String, category: StatusCategory = StatusCategory.INFO) = target?.let { t ->
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null) }
            try {
                service.create(
                    StatusUpdateEntry(
                        target = t,
                        message = message.trim(),
                        category = category,
                        orgId = _state.value.orgId,
                        authorName = session.currentUser.value?.resolvedDisplayName,
                    ),
                )
                refresh()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t post status update.") }
            }
        }
    }

    fun canEdit(entry: StatusUpdateEntry): Boolean {
        if (entry.source != StatusSource.MANUAL) return false
        val user = session.currentUser.value ?: return false
        return user.isSuper() ||
            user.isGeneral() ||
            user.canStaffWrite(_state.value.orgId) ||
            entry.authorUserId == user.id ||
            entry.authorEmail.equals(user.email, ignoreCase = true)
    }

    fun update(entry: StatusUpdateEntry, message: String, category: StatusCategory) = target?.let {
        if (!canEdit(entry)) return@let
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null) }
            try {
                service.update(entry.copy(message = message.trim(), category = category))
                refresh()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t update status.") }
            }
        }
    }

    fun delete(entry: StatusUpdateEntry) = target?.let { t ->
        if (entry.source != StatusSource.MANUAL) return@let
        viewModelScope.launch {
            _state.update { it.copy(errorMessage = null) }
            try {
                service.delete(entry.id, t)
                refresh()
            } catch (error: ApiException) {
                _state.update { it.copy(errorMessage = error.failure.userMessage) }
            } catch (_: Exception) {
                _state.update { it.copy(errorMessage = "Couldn’t delete status update.") }
            }
        }
    }

    private suspend fun resolveOrgId(target: StatusTarget): String? = when (target.type) {
        StatusTargetType.VENUE -> venues.fetchVenueDetail(target.id).venue.orgId
        StatusTargetType.EVENT ->
            OrgCatalog.bySlug[com.ashapps.convene.access.AccessRules.OrgSlug.Hall]
        StatusTargetType.TRANSPORT ->
            OrgCatalog.bySlug[com.ashapps.convene.access.AccessRules.OrgSlug.Transport]
        StatusTargetType.ACCOMMODATION_POOL,
        StatusTargetType.ACCOMMODATION_ROOM,
        ->
            OrgCatalog.bySlug[com.ashapps.convene.access.AccessRules.OrgSlug.Accommodation]
        else -> null
    }
}
