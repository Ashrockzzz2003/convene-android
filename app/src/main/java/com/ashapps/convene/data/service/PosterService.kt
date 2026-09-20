package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface PosterService {
    suspend fun fetchPosters(): List<Poster>
    suspend fun fetchPoster(id: UUID): Poster
    suspend fun createPoster(draft: PosterDraft, requestedBy: String): Poster
    suspend fun updatePoster(id: UUID, draft: PosterDraft): Poster
    suspend fun submitPoster(id: UUID)
    suspend fun approvePoster(id: UUID)
    suspend fun rejectPoster(id: UUID, reason: String = "")
    suspend fun cancelPoster(id: UUID)
    suspend fun addComment(id: UUID, body: String, authorName: String): PosterComment
}

@Singleton
class MockPosterService @Inject constructor() : PosterService {
    private val lock = Mutex()
    private val now = System.currentTimeMillis()
    private val posters = mutableListOf(
        Poster(
            id = uuid("D1000001-0000-4000-8000-000000000001"),
            title = "Main entrance banner",
            details = "Welcome banner for the primary entrance.",
            posterType = PosterType.BANNER,
            status = PosterStatus.APPROVED,
            venueName = "Main Auditorium",
            eventName = "Opening Keynote",
            requestedBy = "Meera S.",
            assignedDesigner = "Design Team",
            version = 3,
            dueAt = now - 86_400_000,
            attachments = listOf(
                PosterAttachment(
                    name = "entrance-v3.pdf",
                    kind = PosterAttachmentKind.PDF,
                    version = 3,
                    sizeLabel = "2.4 MB",
                    dimensions = "12 × 4 ft",
                    uploadedBy = "Design Team",
                ),
            ),
            comments = listOf(
                PosterComment(authorName = "Meera S.", body = "Looks good for install.", version = 3),
            ),
            timeline = listOf(
                PosterTimelineEvent(PosterTimelineKind.CREATED, "Poster request created"),
                PosterTimelineEvent(PosterTimelineKind.STATUS_CHANGED, "Submitted for review"),
                PosterTimelineEvent(PosterTimelineKind.VERSION_UPLOADED, "Version 3 uploaded", "entrance-v3.pdf"),
                PosterTimelineEvent(PosterTimelineKind.STATUS_CHANGED, "Approved"),
            ),
        ),
        Poster(
            id = uuid("D1000002-0000-4000-8000-000000000002"),
            title = "Stage backdrop",
            details = "Closing ceremony visual.",
            posterType = PosterType.BACKDROP,
            status = PosterStatus.IN_REVIEW,
            venueName = "Main Auditorium",
            eventName = "Closing Ceremony",
            requestedBy = "Ravi K.",
            assignedDesigner = "Anita Joseph",
            version = 2,
            dueAt = now + 2 * 86_400_000,
            attachments = listOf(
                PosterAttachment(
                    name = "backdrop-v2.png",
                    kind = PosterAttachmentKind.IMAGE,
                    version = 2,
                    sizeLabel = "8.1 MB",
                    dimensions = "1920 × 1080",
                    uploadedBy = "Anita Joseph",
                ),
            ),
            comments = listOf(
                PosterComment(authorName = "Ravi K.", body = "Please keep Amrita blue accents.", version = 1),
            ),
            timeline = listOf(
                PosterTimelineEvent(PosterTimelineKind.CREATED, "Poster request created"),
                PosterTimelineEvent(PosterTimelineKind.STATUS_CHANGED, "Submitted for review"),
                PosterTimelineEvent(PosterTimelineKind.COMMENT_ADDED, "Comment added"),
            ),
        ),
        Poster(
            id = uuid("D1000003-0000-4000-8000-000000000003"),
            title = "Press backdrop",
            details = "Media interview wall.",
            posterType = PosterType.FLEX,
            status = PosterStatus.DRAFT,
            venueName = "Media & Press Center",
            requestedBy = "Comms Team",
            version = 1,
            dueAt = now + 5 * 86_400_000,
            timeline = listOf(
                PosterTimelineEvent(PosterTimelineKind.CREATED, "Poster request created"),
            ),
        ),
    )

    override suspend fun fetchPosters() = lock.withLock {
        DebugMockLatency.maybeDelay(400)
        posters.sortedByDescending { it.updatedAt }
    }

    override suspend fun fetchPoster(id: UUID) = lock.withLock { posters.first { it.id == id } }

    override suspend fun createPoster(draft: PosterDraft, requestedBy: String) = lock.withLock {
        require(draft.title.isNotBlank())
        require(draft.venueName.isNotBlank())
        Poster(
            id = UUID.randomUUID(),
            title = draft.title.trim(),
            details = draft.details.trim(),
            posterType = draft.posterType,
            status = PosterStatus.DRAFT,
            venueName = draft.venueName.trim(),
            eventName = draft.eventName?.trim()?.ifBlank { null },
            requestedBy = requestedBy,
            assignedDesigner = draft.assignedDesigner?.trim()?.ifBlank { null },
            dueAt = draft.dueAt,
            timeline = listOf(PosterTimelineEvent(PosterTimelineKind.CREATED, "Poster request created")),
        ).also { posters += it }
    }

    override suspend fun updatePoster(id: UUID, draft: PosterDraft) = lock.withLock {
        require(draft.title.isNotBlank())
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        check(!current.isTerminal) { "Approved or cancelled posters cannot be edited." }
        posters[index] = current.copy(
            title = draft.title.trim(),
            details = draft.details.trim(),
            posterType = draft.posterType,
            venueName = draft.venueName.trim(),
            eventName = draft.eventName?.trim()?.ifBlank { null },
            assignedDesigner = draft.assignedDesigner?.trim()?.ifBlank { null },
            dueAt = draft.dueAt,
            version = current.version + 1,
            updatedAt = System.currentTimeMillis(),
            timeline = current.timeline + PosterTimelineEvent(PosterTimelineKind.EDITED, "Details updated", "v${current.version + 1}"),
        )
        posters[index]
    }

    override suspend fun submitPoster(id: UUID) = transition(id, PosterStatus.IN_REVIEW, "Submitted for review")
    override suspend fun approvePoster(id: UUID) = transition(id, PosterStatus.APPROVED, "Approved")
    override suspend fun cancelPoster(id: UUID) = transition(id, PosterStatus.CANCELLED, "Cancelled")

    override suspend fun rejectPoster(id: UUID, reason: String) = lock.withLock {
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        check(current.status == PosterStatus.IN_REVIEW) { "Only posters in review can be rejected." }
        posters[index] = current.copy(
            status = PosterStatus.REJECTED,
            rejectionReason = reason.trim().ifBlank { null },
            updatedAt = System.currentTimeMillis(),
            timeline = current.timeline + PosterTimelineEvent(
                PosterTimelineKind.STATUS_CHANGED,
                "Rejected",
                reason.trim().ifBlank { null },
            ),
        )
    }

    override suspend fun addComment(id: UUID, body: String, authorName: String) = lock.withLock {
        require(body.isNotBlank())
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        val comment = PosterComment(authorName = authorName, body = body.trim(), version = current.version)
        posters[index] = current.copy(
            comments = current.comments + comment,
            updatedAt = System.currentTimeMillis(),
            timeline = current.timeline + PosterTimelineEvent(PosterTimelineKind.COMMENT_ADDED, "Comment added"),
        )
        comment
    }

    private suspend fun transition(id: UUID, status: PosterStatus, message: String) = lock.withLock {
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        val allowed = when (current.status) {
            PosterStatus.DRAFT -> status == PosterStatus.IN_REVIEW || status == PosterStatus.CANCELLED
            PosterStatus.IN_REVIEW -> status == PosterStatus.APPROVED || status == PosterStatus.REJECTED || status == PosterStatus.CANCELLED
            PosterStatus.REJECTED -> status == PosterStatus.IN_REVIEW || status == PosterStatus.CANCELLED
            PosterStatus.APPROVED, PosterStatus.CANCELLED -> false
        }
        check(allowed) { "Invalid poster transition ${current.status} → $status" }
        posters[index] = current.copy(
            status = status,
            rejectionReason = if (status == PosterStatus.REJECTED) current.rejectionReason else null,
            updatedAt = System.currentTimeMillis(),
            timeline = current.timeline + PosterTimelineEvent(PosterTimelineKind.STATUS_CHANGED, message),
        )
    }
}
