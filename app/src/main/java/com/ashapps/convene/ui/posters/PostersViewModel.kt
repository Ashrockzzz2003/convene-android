package com.ashapps.convene.ui.posters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ashapps.convene.access.AccessRules
import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.access.AccessRules.can
import com.ashapps.convene.access.AccessRules.canReviewPoster
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.data.model.ApprovalDecisionStatus
import com.ashapps.convene.data.model.ApprovalReviewerKind
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterAttachmentDownload
import com.ashapps.convene.data.model.PosterAttachmentKind
import com.ashapps.convene.data.model.PosterDraft
import com.ashapps.convene.data.model.PosterStatus
import com.ashapps.convene.data.model.PosterType
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.service.PosterService
import com.ashapps.convene.data.service.VenueService
import com.ashapps.convene.data.service.EventService
import com.ashapps.convene.di.ConveneSession
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PosterUiState(
    val posters: List<Poster> = emptyList(),
    val selected: Poster? = null,
    val versions: List<Poster> = emptyList(),
    val venues: List<com.ashapps.convene.data.model.Venue> = emptyList(),
    val events: List<com.ashapps.convene.data.model.HubEventItem> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val uploading: Boolean = false,
    val errorMessage: String? = null,
    val canWrite: Boolean = false,
    val canReview: Boolean = false,
    val currentUserId: String? = null,
    val filterVenueId: UUID? = null,
    val filterEventId: UUID? = null,
    val query: String = "",
    val statusFilter: PosterStatus? = null,
    val typeFilter: PosterType? = null,
) {
    fun isOptionalReviewer(poster: Poster? = selected): Boolean {
        val uid = currentUserId ?: return false
        return poster?.reviewers?.any {
            it.userId.toString() == uid &&
                it.kind == ApprovalReviewerKind.OPTIONAL &&
                it.status == ApprovalDecisionStatus.PENDING
        } == true
    }

    fun canActOnReview(poster: Poster? = selected): Boolean =
        canReview || isOptionalReviewer(poster)
}

@HiltViewModel
class PostersViewModel @Inject constructor(
    private val service: PosterService,
    private val venueService: VenueService,
    private val eventService: EventService,
    private val session: ConveneSession,
) : ViewModel() {
    private val _state = MutableStateFlow(PosterUiState())
    val state: StateFlow<PosterUiState> = _state.asStateFlow()

    private val prOrgId = OrgCatalog.bySlug.getValue(OrgSlug.Pr)

    init {
        load()
        loadVenues()
        loadEvents()
    }

    fun load(
        venueId: UUID? = _state.value.filterVenueId,
        eventId: UUID? = _state.value.filterEventId,
    ) = viewModelScope.launch {
        val user = session.currentUser.value
        val canWrite = user?.can(AccessRules.Perm.POSTER_WRITE, prOrgId) == true
        val canReview = user?.canReviewPoster(prOrgId) == true
        _state.update {
            it.copy(
                loading = true,
                errorMessage = null,
                filterVenueId = venueId,
                filterEventId = eventId,
                canWrite = canWrite,
                canReview = canReview,
                currentUserId = user?.id,
            )
        }
        try {
            val posters = service.fetchPosters(
                venueId = venueId,
                eventId = eventId,
                status = _state.value.statusFilter,
                posterType = _state.value.typeFilter,
                q = _state.value.query.ifBlank { null },
            )
            _state.update {
                it.copy(
                    posters = posters,
                    loading = false,
                    selected = it.selected?.let { sel ->
                        posters.firstOrNull { p -> p.id == sel.id } ?: sel
                    },
                )
            }
        } catch (error: ApiException) {
            _state.update {
                it.copy(loading = false, errorMessage = error.failure.userMessage)
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(loading = false, errorMessage = "Couldn’t load posters.")
            }
        }
    }

    fun setFilters(status: PosterStatus?, type: PosterType?, query: String) {
        _state.update {
            it.copy(statusFilter = status, typeFilter = type, query = query)
        }
        load()
    }

    fun loadDetail(id: UUID) = viewModelScope.launch {
        _state.update { it.copy(errorMessage = null) }
        try {
            val detail = service.fetchPoster(id)
            val versions = runCatching { service.fetchVersions(id) }.getOrDefault(emptyList())
            _state.update {
                it.copy(
                    selected = detail,
                    versions = versions,
                    posters = it.posters.map { p -> if (p.id == id) detail else p },
                )
            }
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Couldn’t load poster.") }
        }
    }

    private fun loadVenues() = viewModelScope.launch {
        runCatching { venueService.fetchVenues() }.onSuccess { venues ->
            _state.update { it.copy(venues = venues) }
        }
    }

    private fun loadEvents() = viewModelScope.launch {
        runCatching { eventService.fetchEvents() }.onSuccess { events ->
            _state.update { it.copy(events = events) }
        }
    }

    fun eventsForVenue(venueId: UUID?): List<com.ashapps.convene.data.model.HubEventItem> {
        if (venueId == null) return emptyList()
        return _state.value.events.filter { it.event.venueId == venueId }
    }
    fun create(draft: PosterDraft) = mutate {
        val created = service.createPoster(
            draft,
            session.currentUser.value?.resolvedDisplayName ?: "PR desk",
        )
        loadDetail(created.id)
        load()
    }

    fun update(id: UUID, draft: PosterDraft) = mutate {
        service.updatePoster(id, draft)
        loadDetail(id)
        load()
    }

    fun submit(id: UUID) = mutate {
        service.submitPoster(id)
        loadDetail(id)
        load()
    }

    fun approve(id: UUID) = mutate {
        service.approvePoster(id)
        loadDetail(id)
        load()
    }

    fun reject(id: UUID, reason: String) = mutate {
        service.rejectPoster(id, reason)
        loadDetail(id)
        load()
    }

    fun cancel(id: UUID) = mutate {
        service.cancelPoster(id)
        loadDetail(id)
        load()
    }

    fun addComment(id: UUID, body: String) = mutate {
        service.addComment(
            id,
            body,
            session.currentUser.value?.resolvedDisplayName ?: "You",
        )
        loadDetail(id)
    }

    fun addReviewers(id: UUID, userIds: List<UUID>) = mutate {
        service.addReviewers(id, userIds)
        loadDetail(id)
    }

    fun removeReviewer(id: UUID, userId: UUID) = mutate {
        service.removeReviewer(id, userId)
        loadDetail(id)
    }

    fun upload(
        id: UUID,
        bytes: ByteArray,
        fileName: String,
        mimeType: String?,
        kind: PosterAttachmentKind,
        dimensions: String?,
    ) = viewModelScope.launch {
        _state.update { it.copy(uploading = true, errorMessage = null) }
        try {
            service.uploadAttachment(id, bytes, fileName, mimeType, kind, dimensions)
            loadDetail(id)
            load()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessage = "Upload failed.") }
        } finally {
            _state.update { it.copy(uploading = false) }
        }
    }

    fun refreshAttachment(
        lineageId: UUID,
        attachmentId: UUID,
        onResult: (PosterAttachmentDownload) -> Unit,
    ) = viewModelScope.launch {
        try {
            onResult(service.refreshAttachmentDownload(lineageId, attachmentId))
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        }
    }

    fun clearError() = _state.update { it.copy(errorMessage = null) }

    private fun mutate(block: suspend () -> Unit) = viewModelScope.launch {
        _state.update { it.copy(saving = true, errorMessage = null) }
        try {
            block()
        } catch (error: ApiException) {
            _state.update { it.copy(errorMessage = error.failure.userMessage) }
        } catch (error: Exception) {
            _state.update {
                it.copy(errorMessage = error.message ?: "Something went wrong.")
            }
        } finally {
            _state.update { it.copy(saving = false) }
        }
    }
}
