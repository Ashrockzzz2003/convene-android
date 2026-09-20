package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FinanceService {
    suspend fun fetchProcurements(): List<FinanceProcurement>
    suspend fun fetchBills(): List<FinanceBill>
    suspend fun createBill(draft: BillDraft)
    suspend fun updateBill(id: UUID, draft: BillDraft)
    suspend fun cancelBill(id: UUID)
    suspend fun updateProcurementStatus(id: UUID, status: FinanceWorkflowStatus)
    suspend fun addProcurementComment(id: UUID, body: String, authorName: String): FinanceComment
    suspend fun editProcurementComment(procurementId: UUID, commentId: UUID, body: String): FinanceComment
    suspend fun removeProcurementComment(procurementId: UUID, commentId: UUID)
}

@Singleton
class MockFinanceService @Inject constructor() : FinanceService {
    private val lock = Mutex()
    private val now = System.currentTimeMillis()
    private val lightingId = uuid("FA000001-0000-4000-8000-000000000001")
    private val cateringId = uuid("FA000002-0000-4000-8000-000000000002")
    private val signageId = uuid("FA000003-0000-4000-8000-000000000003")
    private val bill1 = uuid("FB000001-0000-4000-8000-000000000001")
    private val bill2 = uuid("FB000002-0000-4000-8000-000000000002")

    private val procurements = mutableListOf(
        FinanceProcurement(
            id = lightingId,
            title = "Main stage lighting",
            purpose = "Lighting rig and control desk for the closing ceremony.",
            category = "Production",
            venueName = "Grand Auditorium",
            requestedBy = "Ananya Rao",
            vendorName = "Lotus Event Rentals",
            amount = Money(18_750_000),
            status = FinanceWorkflowStatus.PENDING_APPROVAL,
            neededBy = now + 3 * 86_400_000,
            comments = listOf(
                FinanceComment(authorName = "Finance Desk", body = "Vendor quote attached offline."),
            ),
            timeline = listOf(
                FinanceTimelineEvent("Created", "Procurement request opened"),
                FinanceTimelineEvent("Sent for approval", "Waiting on finance lead"),
                FinanceTimelineEvent("Bill linked", "INV-2026-041"),
            ),
            linkedBillIds = listOf(bill1),
        ),
        FinanceProcurement(
            id = cateringId,
            title = "Volunteer catering",
            purpose = "Lunch and refreshments for 240 volunteers.",
            category = "Food",
            venueName = "Convention Centre",
            requestedBy = "Rahul Menon",
            vendorName = "Saffron Kitchens",
            amount = Money(8_420_000),
            status = FinanceWorkflowStatus.APPROVED,
            neededBy = now + 86_400_000,
            timeline = listOf(
                FinanceTimelineEvent("Created"),
                FinanceTimelineEvent("Sent for approval"),
                FinanceTimelineEvent("Approved", "Cleared by finance"),
                FinanceTimelineEvent("Bill linked", "CAT-7782"),
            ),
            linkedBillIds = listOf(bill2),
        ),
        FinanceProcurement(
            id = signageId,
            title = "Directional signage",
            purpose = "Weatherproof wayfinding signs.",
            category = "Design",
            venueName = "All venues",
            requestedBy = "Meera Shah",
            vendorName = "Northstar Prints",
            amount = Money(3_680_000),
            status = FinanceWorkflowStatus.REJECTED,
            neededBy = now + 5 * 86_400_000,
            comments = listOf(
                FinanceComment(authorName = "Finance Desk", body = "Need revised quote under ₹30k."),
            ),
            timeline = listOf(
                FinanceTimelineEvent("Created"),
                FinanceTimelineEvent("Sent for approval"),
                FinanceTimelineEvent("Rejected", "Over budget"),
            ),
        ),
    )

    private val bills = mutableListOf(
        FinanceBill(
            id = bill1,
            procurementId = lightingId,
            billNumber = "INV-2026-041",
            vendorName = "Lotus Event Rentals",
            amount = Money(18_750_000),
            status = BillStatus.SUBMITTED,
            notes = "Stage and lighting advance.",
            issuedAt = now - 2 * 86_400_000,
            dueAt = now + 5 * 86_400_000,
        ),
        FinanceBill(
            id = bill2,
            procurementId = cateringId,
            billNumber = "CAT-7782",
            vendorName = "Saffron Kitchens",
            amount = Money(8_420_000),
            status = BillStatus.PAID,
            issuedAt = now - 10 * 86_400_000,
            dueAt = now - 3 * 86_400_000,
        ),
    )

    override suspend fun fetchProcurements() = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        procurements.toList()
    }

    override suspend fun fetchBills() = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        bills.toList()
    }

    override suspend fun createBill(draft: BillDraft) = lock.withLock {
        require(draft.billNumber.isNotBlank())
        require(draft.vendorName.isNotBlank())
        require(draft.amount.paise > 0)
        val bill = FinanceBill(
            procurementId = draft.procurementId,
            billNumber = draft.billNumber.trim(),
            vendorName = draft.vendorName.trim(),
            amount = draft.amount,
            status = draft.status,
            notes = draft.notes.trim(),
            issuedAt = draft.issuedAt,
            dueAt = draft.dueAt,
        )
        bills += bill
        draft.procurementId?.let { linkBill(it, bill.id, bill.billNumber) }
        Unit
    }

    override suspend fun updateBill(id: UUID, draft: BillDraft) = lock.withLock {
        val index = bills.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = bills[index]
        check(current.status != BillStatus.CANCELLED) { "Cancelled bills cannot be edited." }
        val oldProcurement = current.procurementId
        bills[index] = current.copy(
            procurementId = draft.procurementId,
            billNumber = draft.billNumber.trim(),
            vendorName = draft.vendorName.trim(),
            amount = draft.amount,
            status = draft.status,
            notes = draft.notes.trim(),
            issuedAt = draft.issuedAt,
            dueAt = draft.dueAt,
        )
        if (oldProcurement != draft.procurementId) {
            oldProcurement?.let { unlinkBill(it, id) }
            draft.procurementId?.let { linkBill(it, id, draft.billNumber.trim()) }
        }
    }

    override suspend fun cancelBill(id: UUID) = lock.withLock {
        val index = bills.indexOfFirst { it.id == id }.also { check(it >= 0) }
        bills[index] = bills[index].copy(status = BillStatus.CANCELLED)
    }

    override suspend fun updateProcurementStatus(id: UUID, status: FinanceWorkflowStatus) = lock.withLock {
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = procurements[index]
        val allowed = when (current.status) {
            FinanceWorkflowStatus.DRAFT, FinanceWorkflowStatus.REJECTED ->
                status == FinanceWorkflowStatus.PENDING_APPROVAL || status == FinanceWorkflowStatus.CANCELLED
            FinanceWorkflowStatus.PENDING_APPROVAL ->
                status == FinanceWorkflowStatus.APPROVED ||
                    status == FinanceWorkflowStatus.REJECTED ||
                    status == FinanceWorkflowStatus.CANCELLED
            else -> false
        }
        check(allowed) { "Invalid procurement transition ${current.status} → $status" }
        val title = when (status) {
            FinanceWorkflowStatus.PENDING_APPROVAL -> "Sent for approval"
            FinanceWorkflowStatus.APPROVED -> "Approved"
            FinanceWorkflowStatus.REJECTED -> "Rejected"
            FinanceWorkflowStatus.CANCELLED -> "Cancelled"
            else -> status.name
        }
        procurements[index] = current.copy(
            status = status,
            timeline = current.timeline + FinanceTimelineEvent(title),
        )
    }

    override suspend fun addProcurementComment(id: UUID, body: String, authorName: String) = lock.withLock {
        require(body.isNotBlank())
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val comment = FinanceComment(authorName = authorName, body = body.trim())
        val current = procurements[index]
        procurements[index] = current.copy(
            comments = current.comments + comment,
            timeline = current.timeline + FinanceTimelineEvent("Comment added"),
        )
        comment
    }

    override suspend fun editProcurementComment(procurementId: UUID, commentId: UUID, body: String) = lock.withLock {
        require(body.isNotBlank())
        val pIndex = procurements.indexOfFirst { it.id == procurementId }.also { check(it >= 0) }
        val current = procurements[pIndex]
        val comments = current.comments.toMutableList()
        val cIndex = comments.indexOfFirst { it.id == commentId }.also { check(it >= 0) }
        val updated = comments[cIndex].copy(
            body = body.trim(),
            version = comments[cIndex].version + 1,
            updatedAt = System.currentTimeMillis(),
        )
        comments[cIndex] = updated
        procurements[pIndex] = current.copy(comments = comments)
        updated
    }

    override suspend fun removeProcurementComment(procurementId: UUID, commentId: UUID) = lock.withLock {
        val pIndex = procurements.indexOfFirst { it.id == procurementId }.also { check(it >= 0) }
        val current = procurements[pIndex]
        check(current.comments.any { it.id == commentId })
        procurements[pIndex] = current.copy(comments = current.comments.filterNot { it.id == commentId })
    }

    private fun linkBill(procurementId: UUID, billId: UUID, billNumber: String) {
        val index = procurements.indexOfFirst { it.id == procurementId }
        if (index < 0) return
        val current = procurements[index]
        if (billId in current.linkedBillIds) return
        procurements[index] = current.copy(
            linkedBillIds = current.linkedBillIds + billId,
            timeline = current.timeline + FinanceTimelineEvent("Bill linked", billNumber),
        )
    }

    private fun unlinkBill(procurementId: UUID, billId: UUID) {
        val index = procurements.indexOfFirst { it.id == procurementId }
        if (index < 0) return
        val current = procurements[index]
        procurements[index] = current.copy(linkedBillIds = current.linkedBillIds.filterNot { it == billId })
    }
}
