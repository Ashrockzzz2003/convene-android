package com.ashapps.convene.data.model

import java.util.UUID

@JvmInline value class Money(val paise: Long) {
    fun formatted(): String = "₹%,.2f".format(paise / 100.0)

    companion object {
        fun fromCents(cents: Long?): Money = Money(cents ?: 0L)
    }
}

/** API statuses: DRAFT → IN_REVIEW → APPROVED | REJECTED | CANCELLED */
enum class FinanceWorkflowStatus { DRAFT, IN_REVIEW, APPROVED, REJECTED, CANCELLED }

enum class FinanceSettlement { NONE, PENDING_DISPATCH, PARTIALLY_DISPATCHED, DISPATCHED }

data class ProcurementSummary(
    val incomeRupees: Long = 0,
    val availableRupees: Long = 0,
    val pendingDispatchRupees: Long = 0,
    val dispatchedRupees: Long = 0,
)

/** Bill statuses mirror procurement workflow (multipart upload starts as DRAFT). */
enum class BillStatus { DRAFT, IN_REVIEW, APPROVED, REJECTED, CANCELLED }

data class FinanceComment(
    val id: UUID = UUID.randomUUID(),
    val authorName: String,
    val authorEmail: String? = null,
    val body: String,
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
)

data class FinanceTimelineEvent(
    val title: String,
    val detail: String? = null,
    val actorName: String? = null,
    val actorEmail: String? = null,
    val id: UUID = UUID.randomUUID(),
    val occurredAt: Long = System.currentTimeMillis(),
)

data class FinanceProcurement(
    val id: UUID,
    val title: String,
    val purpose: String,
    val verticalOrgId: String? = null,
    val orgId: String? = null,
    val category: String = "",
    val venueId: UUID? = null,
    val eventId: UUID? = null,
    val venueName: String = "",
    val eventName: String? = null,
    val requestedBy: String = "",
    val requestedByUserId: UUID? = null,
    val vendorName: String = "",
    val amount: Money,
    val status: FinanceWorkflowStatus,
    val neededBy: Long? = null,
    val rejectionReason: String? = null,
    val comments: List<FinanceComment> = emptyList(),
    val timeline: List<FinanceTimelineEvent> = emptyList(),
    val linkedBillIds: List<UUID> = emptyList(),
    val bills: List<FinanceBill> = emptyList(),
    val reviewers: List<ApprovalReviewer> = emptyList(),
    val reviewSummary: ApprovalReviewSummary? = null,
    val settlement: FinanceSettlement = FinanceSettlement.NONE,
    val dispatchedCents: Long? = null,
    val pendingDispatchCents: Long? = null,
) {
    val isTerminal: Boolean
        get() = status == FinanceWorkflowStatus.APPROVED ||
            status == FinanceWorkflowStatus.CANCELLED ||
            status == FinanceWorkflowStatus.REJECTED
}

data class FinanceBill(
    val id: UUID = UUID.randomUUID(),
    val lineageId: UUID? = null,
    val version: Int = 1,
    val procurementId: UUID? = null,
    val billNumber: String = "",
    val fileName: String = "",
    val mimeType: String? = null,
    val vendorName: String = "",
    val amount: Money = Money(0),
    val status: BillStatus = BillStatus.DRAFT,
    val notes: String = "",
    val downloadUrl: String? = null,
    val expiresAt: Long? = null,
    val issuedAt: Long = System.currentTimeMillis(),
    val dueAt: Long = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
    val reviewers: List<ApprovalReviewer> = emptyList(),
    val reviewSummary: ApprovalReviewSummary? = null,
) {
    val displayName: String
        get() = fileName.ifBlank { billNumber }.ifBlank { "Bill" }

    val isImagePreviewable: Boolean
        get() {
            val mime = mimeType?.lowercase().orEmpty()
            if (mime.startsWith("image/")) return true
            return when (fileName.substringAfterLast('.', "").lowercase()) {
                "png", "jpg", "jpeg", "gif", "webp", "heic", "bmp" -> true
                else -> false
            }
        }

    val isOverdue: Boolean
        get() = status != BillStatus.APPROVED &&
            status != BillStatus.CANCELLED &&
            dueAt < System.currentTimeMillis()
}

data class ProcurementDraft(
    val title: String,
    val description: String = "",
    val verticalOrgId: String,
    val amountCents: Long? = null,
    val venueId: UUID? = null,
    val eventId: UUID? = null,
    val venueName: String = "",
    val eventName: String? = null,
)

data class StageAssignee(
    val stage: Int,
    val userId: UUID,
)

data class BillUploadDraft(
    val procurementId: UUID,
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String?,
    val amountCents: Long? = null,
)

data class BillFileReplaceDraft(
    val lineageId: UUID,
    val bytes: ByteArray,
    val fileName: String,
    val mimeType: String?,
)

/** Legacy mock editor payload — kept for mock update path. */
data class BillDraft(
    val procurementId: UUID? = null,
    val billNumber: String,
    val vendorName: String,
    val amount: Money,
    val status: BillStatus = BillStatus.DRAFT,
    val notes: String = "",
    val issuedAt: Long = System.currentTimeMillis(),
    val dueAt: Long = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
)
