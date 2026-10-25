package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.ApprovalDecisionStatus
import com.ashapps.convene.data.model.ApprovalReviewSummary
import com.ashapps.convene.data.model.ApprovalReviewer
import com.ashapps.convene.data.model.ApprovalReviewerKind
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterAttachment
import com.ashapps.convene.data.model.PosterAttachmentDownload
import com.ashapps.convene.data.model.PosterAttachmentKind
import com.ashapps.convene.data.model.PosterComment
import com.ashapps.convene.data.model.PosterDraft
import com.ashapps.convene.data.model.PosterStatus
import com.ashapps.convene.data.model.PosterTimelineEvent
import com.ashapps.convene.data.model.PosterTimelineKind
import com.ashapps.convene.data.model.PosterType
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface PosterService {
    suspend fun fetchPosters(
        venueId: UUID? = null,
        eventId: UUID? = null,
        status: PosterStatus? = null,
        posterType: PosterType? = null,
        q: String? = null,
    ): List<Poster>

    suspend fun fetchPoster(id: UUID): Poster
    suspend fun createPoster(draft: PosterDraft, requestedBy: String): Poster
    suspend fun updatePoster(id: UUID, draft: PosterDraft): Poster
    suspend fun submitPoster(id: UUID): Poster
    suspend fun approvePoster(id: UUID): Poster
    suspend fun rejectPoster(id: UUID, reason: String = ""): Poster
    suspend fun cancelPoster(id: UUID): Poster
    suspend fun addComment(id: UUID, body: String, authorName: String): PosterComment
    suspend fun fetchVersions(id: UUID): List<Poster>
    suspend fun uploadAttachment(
        id: UUID,
        bytes: ByteArray,
        fileName: String,
        mimeType: String?,
        kind: PosterAttachmentKind,
        dimensions: String? = null,
    ): Poster

    suspend fun refreshAttachmentDownload(
        lineageId: UUID,
        attachmentId: UUID,
    ): PosterAttachmentDownload

    suspend fun addReviewers(id: UUID, userIds: List<UUID>): Poster
    suspend fun removeReviewer(id: UUID, userId: UUID): Poster
}

@Singleton
class MockPosterService @Inject constructor() : PosterService {
    private val lock = Mutex()
    private val now = System.currentTimeMillis()
    private val versions = mutableMapOf<UUID, MutableList<Poster>>()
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
                    downloadUrl = "https://example.com/entrance-v3.pdf",
                ),
            ),
            reviewSummary = ApprovalReviewSummary(
                prAdminApprovalRequired = true,
                prAdminApproved = true,
            ),
            reviewers = listOf(
                ApprovalReviewer(
                    userId = uuid("A1000001-0000-4000-8000-000000000001"),
                    name = "Ada",
                    kind = ApprovalReviewerKind.PR_ADMIN,
                    status = ApprovalDecisionStatus.APPROVED,
                    decidedAt = now - 3_600_000,
                ),
            ),
            comments = listOf(
                PosterComment(authorName = "Meera S.", body = "Looks good for install.", version = 3),
            ),
            timeline = listOf(
                PosterTimelineEvent(PosterTimelineKind.CREATED, "Poster request created"),
                PosterTimelineEvent(PosterTimelineKind.STATUS_CHANGED, "Submitted for review"),
                PosterTimelineEvent(PosterTimelineKind.VERSION_UPLOADED, "Version 3 uploaded", "entrance-v3.pdf"),
                PosterTimelineEvent(PosterTimelineKind.REVIEW_RECORDED, "Design admin approved"),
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
                    downloadUrl = "https://picsum.photos/800/600",
                    expiresAt = now + 300_000,
                ),
            ),
            reviewSummary = ApprovalReviewSummary(
                prAdminApprovalRequired = true,
                prAdminApproved = false,
            ),
            reviewers = listOf(
                ApprovalReviewer(
                    userId = uuid("A1000002-0000-4000-8000-000000000002"),
                    name = "Bob",
                    kind = ApprovalReviewerKind.OPTIONAL,
                    status = ApprovalDecisionStatus.PENDING,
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
            reviewSummary = ApprovalReviewSummary(
                prAdminApprovalRequired = true,
                prAdminApproved = false,
            ),
            timeline = listOf(
                PosterTimelineEvent(PosterTimelineKind.CREATED, "Poster request created"),
            ),
        ),
    )

    init {
        posters.forEach { versions[it.id] = mutableListOf(it) }
    }

    override suspend fun fetchPosters(
        venueId: UUID?,
        eventId: UUID?,
        status: PosterStatus?,
        posterType: PosterType?,
        q: String?,
    ) = lock.withLock {
        DebugMockLatency.maybeDelay(400)
        posters
            .asSequence()
            .filter { venueId == null || it.venueId == venueId }
            .filter { eventId == null || it.eventId == eventId }
            .filter { status == null || it.status == status }
            .filter { posterType == null || it.posterType == posterType }
            .filter {
                q.isNullOrBlank() ||
                    it.title.contains(q, ignoreCase = true) ||
                    it.details.contains(q, ignoreCase = true)
            }
            .sortedByDescending { it.updatedAt }
            .toList()
    }

    override suspend fun fetchPoster(id: UUID) = lock.withLock { posters.first { it.id == id } }

    override suspend fun createPoster(draft: PosterDraft, requestedBy: String) = lock.withLock {
        require(draft.title.isNotBlank())
        val poster = Poster(
            id = UUID.randomUUID(),
            title = draft.title.trim(),
            details = draft.details.trim(),
            posterType = draft.posterType,
            audienceType = draft.audienceType,
            status = PosterStatus.DRAFT,
            venueName = draft.venueName.trim(),
            eventName = draft.eventName?.trim()?.ifBlank { null },
            venueId = draft.venueId,
            eventId = draft.eventId,
            requestedBy = requestedBy,
            assignedDesigner = draft.assignedDesigner?.trim()?.ifBlank { null },
            dueAt = draft.dueAt,
            reviewSummary = ApprovalReviewSummary(
                prAdminApprovalRequired = true,
                prAdminApproved = false,
            ),
            timeline = listOf(PosterTimelineEvent(PosterTimelineKind.CREATED, "Poster request created")),
        )
        posters += poster
        versions[poster.id] = mutableListOf(poster)
        poster
    }

    override suspend fun updatePoster(id: UUID, draft: PosterDraft) = lock.withLock {
        require(draft.title.isNotBlank())
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        check(!current.isTerminal) { "Approved or cancelled posters cannot be edited." }
        val bumped = current.copy(
            title = draft.title.trim(),
            details = draft.details.trim(),
            posterType = draft.posterType,
            audienceType = draft.audienceType,
            assignedDesigner = draft.assignedDesigner?.trim()?.ifBlank { null },
            dueAt = draft.dueAt,
            version = current.version + 1,
            updatedAt = System.currentTimeMillis(),
            timeline = current.timeline + PosterTimelineEvent(
                PosterTimelineKind.EDITED,
                "Details updated",
                "v${current.version + 1}",
            ),
        )
        posters[index] = bumped
        versions.getOrPut(id) { mutableListOf() }.add(bumped)
        bumped
    }

    override suspend fun submitPoster(id: UUID) =
        transition(id, PosterStatus.IN_REVIEW, "Submitted for review")

    override suspend fun approvePoster(id: UUID) = lock.withLock {
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        check(current.status == PosterStatus.IN_REVIEW)
        val admin = ApprovalReviewer(
            userId = uuid("A1000001-0000-4000-8000-000000000001"),
            name = "Design Admin",
            kind = ApprovalReviewerKind.PR_ADMIN,
            status = ApprovalDecisionStatus.APPROVED,
            decidedAt = System.currentTimeMillis(),
        )
        val reviewers = current.reviewers
            .filterNot { it.kind == ApprovalReviewerKind.PR_ADMIN }
            .plus(admin)
        posters[index] = current.copy(
            status = PosterStatus.APPROVED,
            reviewers = reviewers,
            reviewSummary = ApprovalReviewSummary(
                prAdminApprovalRequired = true,
                prAdminApproved = true,
            ),
            updatedAt = System.currentTimeMillis(),
            timeline = current.timeline +
                PosterTimelineEvent(PosterTimelineKind.REVIEW_RECORDED, "Design admin approved") +
                PosterTimelineEvent(PosterTimelineKind.STATUS_CHANGED, "Approved"),
        )
        posters[index]
    }

    override suspend fun cancelPoster(id: UUID) =
        transition(id, PosterStatus.CANCELLED, "Cancelled")

    override suspend fun rejectPoster(id: UUID, reason: String) = lock.withLock {
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        check(current.status == PosterStatus.IN_REVIEW) { "Only posters in review can be rejected." }
        posters[index] = current.copy(
            status = PosterStatus.REJECTED,
            rejectionReason = reason.trim().ifBlank { null },
            reviewSummary = ApprovalReviewSummary(
                prAdminApprovalRequired = true,
                prAdminApproved = false,
            ),
            updatedAt = System.currentTimeMillis(),
            timeline = current.timeline + PosterTimelineEvent(
                PosterTimelineKind.STATUS_CHANGED,
                "Rejected",
                reason.trim().ifBlank { null },
            ),
        )
        posters[index]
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

    override suspend fun fetchVersions(id: UUID) = lock.withLock {
        versions[id]?.toList() ?: listOf(posters.first { it.id == id })
    }

    override suspend fun uploadAttachment(
        id: UUID,
        bytes: ByteArray,
        fileName: String,
        mimeType: String?,
        kind: PosterAttachmentKind,
        dimensions: String?,
    ) = lock.withLock {
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        check(!current.isTerminal)
        val attachment = PosterAttachment(
            name = fileName,
            kind = kind,
            version = current.version + 1,
            sizeLabel = "${bytes.size / 1024} KB",
            sizeBytes = bytes.size.toLong(),
            dimensions = dimensions,
            uploadedBy = "You",
            downloadUrl = "https://picsum.photos/seed/${UUID.randomUUID()}/800/600",
            expiresAt = System.currentTimeMillis() + 300_000,
        )
        val bumped = current.copy(
            version = current.version + 1,
            attachments = current.attachments.map { it.copy(version = current.version + 1) } + attachment,
            updatedAt = System.currentTimeMillis(),
            timeline = current.timeline + PosterTimelineEvent(
                PosterTimelineKind.VERSION_UPLOADED,
                "Attachment uploaded",
                fileName,
            ),
        )
        posters[index] = bumped
        versions.getOrPut(id) { mutableListOf() }.add(bumped)
        bumped
    }

    override suspend fun refreshAttachmentDownload(
        lineageId: UUID,
        attachmentId: UUID,
    ) = lock.withLock {
        val poster = posters.first { it.id == lineageId }
        val attachment = poster.attachments.first { it.id == attachmentId }
        PosterAttachmentDownload(
            id = attachment.id,
            name = attachment.name,
            kind = attachment.kind,
            downloadUrl = attachment.downloadUrl ?: "https://picsum.photos/800/600",
            expiresAt = System.currentTimeMillis() + 300_000,
        )
    }

    override suspend fun addReviewers(id: UUID, userIds: List<UUID>) = lock.withLock {
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        val existing = current.reviewers.map { it.userId }.toSet()
        val added = userIds.filterNot { it in existing }.map { uid ->
            ApprovalReviewer(
                userId = uid,
                name = "Reviewer ${uid.toString().take(4)}",
                kind = ApprovalReviewerKind.OPTIONAL,
                status = ApprovalDecisionStatus.PENDING,
            )
        }
        posters[index] = current.copy(
            reviewers = current.reviewers + added,
            updatedAt = System.currentTimeMillis(),
        )
        posters[index]
    }

    override suspend fun removeReviewer(id: UUID, userId: UUID) = lock.withLock {
        val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = posters[index]
        posters[index] = current.copy(
            reviewers = current.reviewers.filterNot {
                it.userId == userId &&
                    it.kind.isOptionalLike &&
                    it.status == ApprovalDecisionStatus.PENDING
            },
            updatedAt = System.currentTimeMillis(),
        )
        posters[index]
    }

    private suspend fun transition(id: UUID, status: PosterStatus, message: String): Poster =
        lock.withLock {
            val index = posters.indexOfFirst { it.id == id }.also { check(it >= 0) }
            val current = posters[index]
            val allowed = when (current.status) {
                PosterStatus.DRAFT -> status == PosterStatus.IN_REVIEW || status == PosterStatus.CANCELLED
                PosterStatus.IN_REVIEW ->
                    status == PosterStatus.APPROVED ||
                        status == PosterStatus.REJECTED ||
                        status == PosterStatus.CANCELLED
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
            posters[index]
        }
}
