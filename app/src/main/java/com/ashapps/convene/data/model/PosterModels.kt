package com.ashapps.convene.data.model

import java.util.UUID

enum class PosterType {
    BANNER, FLEX, STANDEE, BACKDROP, DIGITAL_DISPLAY, SOCIAL, BADGE, SIGNAGE, ID_CARD,
}

fun posterAudienceOptions(): List<String> =
    StaffCategory.entries.map { it.name } + ConferenceRole.entries.map { it.name }

fun String.audienceLabel(): String =
    lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

enum class PosterStatus { DRAFT, IN_REVIEW, APPROVED, REJECTED, CANCELLED }

enum class PosterAttachmentKind { IMAGE, PDF, VECTOR }

data class PosterAttachment(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val kind: PosterAttachmentKind,
    val version: Int = 1,
    val sizeLabel: String = "",
    val sizeBytes: Long? = null,
    val dimensions: String? = null,
    val uploadedBy: String = "",
    val downloadUrl: String? = null,
    val expiresAt: Long? = null,
)

data class PosterComment(
    val id: UUID = UUID.randomUUID(),
    val authorName: String,
    val authorEmail: String? = null,
    val body: String,
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class PosterTimelineKind {
    CREATED, EDITED, VERSION_UPLOADED, STATUS_CHANGED, COMMENT_ADDED, REVIEW_RECORDED,
}

data class PosterTimelineEvent(
    val kind: PosterTimelineKind,
    val message: String,
    val detail: String? = null,
    val actorName: String? = null,
    val actorEmail: String? = null,
    val id: UUID = UUID.randomUUID(),
    val occurredAt: Long = System.currentTimeMillis(),
)

data class Poster(
    val id: UUID,
    val title: String,
    val details: String,
    val posterType: PosterType,
    val audienceType: String? = null,
    val status: PosterStatus,
    val venueName: String = "",
    val eventName: String? = null,
    val orgId: String? = null,
    val venueId: UUID? = null,
    val eventId: UUID? = null,
    val requestedBy: String = "",
    val requestedByUserId: UUID? = null,
    val assignedDesigner: String? = null,
    val rejectionReason: String? = null,
    val version: Int = 1,
    val dueAt: Long? = null,
    val attachments: List<PosterAttachment> = emptyList(),
    val comments: List<PosterComment> = emptyList(),
    val timeline: List<PosterTimelineEvent> = emptyList(),
    val reviewers: List<ApprovalReviewer> = emptyList(),
    val reviewSummary: ApprovalReviewSummary? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isTerminal: Boolean
        get() = status == PosterStatus.APPROVED || status == PosterStatus.CANCELLED

    val isOverdue: Boolean
        get() = dueAt != null && dueAt < System.currentTimeMillis() && !isTerminal
}

/** Newest image on the head (uploads append; API lists oldest→newest). */
fun List<PosterAttachment>.primaryArtwork(): PosterAttachment? {
    val images = filter { it.kind == PosterAttachmentKind.IMAGE && !it.downloadUrl.isNullOrBlank() }
    if (images.isNotEmpty()) return images.last()
    return lastOrNull()
}

fun Poster.primaryArtwork(): PosterAttachment? = attachments.primaryArtwork()

data class PosterDraft(
    val title: String,
    val details: String,
    val posterType: PosterType,
    val audienceType: String? = null,
    val venueId: UUID? = null,
    val eventId: UUID? = null,
    val venueName: String = "",
    val eventName: String? = null,
    val assignedDesigner: String? = null,
    val dueAt: Long? = null,
    val lockVenueEvent: Boolean = false,
)

data class PosterAttachmentDownload(
    val id: UUID,
    val name: String,
    val kind: PosterAttachmentKind,
    val downloadUrl: String,
    val expiresAt: Long?,
)
