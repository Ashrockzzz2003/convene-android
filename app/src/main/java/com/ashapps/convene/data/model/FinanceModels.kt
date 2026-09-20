package com.ashapps.convene.data.model

import java.util.UUID

@JvmInline value class Money(val paise: Long) {
    fun formatted(): String = "₹%,.2f".format(paise / 100.0)
}

enum class FinanceWorkflowStatus { DRAFT, PENDING_APPROVAL, APPROVED, REJECTED, CANCELLED }

enum class BillStatus { DRAFT, SUBMITTED, PAID, CANCELLED }

data class FinanceComment(
    val id: UUID = UUID.randomUUID(),
    val authorName: String,
    val body: String,
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
)

data class FinanceTimelineEvent(
    val title: String,
    val detail: String? = null,
    val id: UUID = UUID.randomUUID(),
    val occurredAt: Long = System.currentTimeMillis(),
)

data class FinanceProcurement(
    val id: UUID,
    val title: String,
    val purpose: String,
    val category: String,
    val venueName: String,
    val requestedBy: String,
    val vendorName: String,
    val amount: Money,
    val status: FinanceWorkflowStatus,
    val neededBy: Long? = null,
    val comments: List<FinanceComment> = emptyList(),
    val timeline: List<FinanceTimelineEvent> = emptyList(),
    val linkedBillIds: List<UUID> = emptyList(),
) {
    val isTerminal: Boolean
        get() = status == FinanceWorkflowStatus.APPROVED || status == FinanceWorkflowStatus.CANCELLED
}

data class FinanceBill(
    val id: UUID = UUID.randomUUID(),
    val procurementId: UUID? = null,
    val billNumber: String,
    val vendorName: String,
    val amount: Money,
    val status: BillStatus,
    val notes: String = "",
    val issuedAt: Long = System.currentTimeMillis(),
    val dueAt: Long = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
) {
    val isOverdue: Boolean
        get() = status != BillStatus.PAID && status != BillStatus.CANCELLED && dueAt < System.currentTimeMillis()
}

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
