package com.ashapps.convene.data.model

import java.util.UUID

enum class PosterType {
    BANNER, FLEX, STANDEE, BACKDROP, DIGITAL_DISPLAY, SOCIAL, BADGE, SIGNAGE,
}

enum class PosterStatus { DRAFT, IN_REVIEW, APPROVED, REJECTED, CANCELLED }

enum class PosterAttachmentKind { IMAGE, PDF, VECTOR }

data class PosterAttachment(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val kind: PosterAttachmentKind,
    val version: Int,
    val sizeLabel: String,
    val dimensions: String? = null,
    val uploadedBy: String,
)

data class PosterComment(
    val id: UUID = UUID.randomUUID(),
    val authorName: String,
    val body: String,
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class PosterTimelineKind {
    CREATED, EDITED, VERSION_UPLOADED, STATUS_CHANGED, COMMENT_ADDED,
}

data class PosterTimelineEvent(
    val kind: PosterTimelineKind,
    val message: String,
    val detail: String? = null,
    val id: UUID = UUID.randomUUID(),
    val occurredAt: Long = System.currentTimeMillis(),
)

data class Poster(
    val id: UUID,
    val title: String,
    val details: String,
    val posterType: PosterType,
    val status: PosterStatus,
    val venueName: String,
    val eventName: String? = null,
    val requestedBy: String,
    val assignedDesigner: String? = null,
    val rejectionReason: String? = null,
    val version: Int = 1,
    val dueAt: Long? = null,
    val attachments: List<PosterAttachment> = emptyList(),
    val comments: List<PosterComment> = emptyList(),
    val timeline: List<PosterTimelineEvent> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isTerminal: Boolean
        get() = status == PosterStatus.APPROVED || status == PosterStatus.CANCELLED

    val isOverdue: Boolean
        get() = dueAt != null && dueAt < System.currentTimeMillis() && !isTerminal
}

data class PosterDraft(
    val title: String,
    val details: String,
    val posterType: PosterType,
    val venueName: String,
    val eventName: String? = null,
    val assignedDesigner: String? = null,
    val dueAt: Long? = null,
)
