package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.BillDraft
import com.ashapps.convene.data.model.BillFileReplaceDraft
import com.ashapps.convene.data.model.BillStatus
import com.ashapps.convene.data.model.BillUploadDraft
import com.ashapps.convene.data.model.FinanceBill
import com.ashapps.convene.data.model.FinanceComment
import com.ashapps.convene.data.model.FinanceProcurement
import com.ashapps.convene.data.model.FinanceSettlement
import com.ashapps.convene.data.model.FinanceTimelineEvent
import com.ashapps.convene.data.model.FinanceWorkflowStatus
import com.ashapps.convene.data.model.Money
import com.ashapps.convene.data.model.ProcurementDraft
import com.ashapps.convene.data.model.ProcurementSummary
import com.ashapps.convene.data.model.StageAssignee
import com.ashapps.convene.data.remote.ConfirmBillRequest
import com.ashapps.convene.data.remote.CreateProcurementRequest
import com.ashapps.convene.data.remote.DispatchAmountRequest
import com.ashapps.convene.data.remote.ObjectStoreUploader
import com.ashapps.convene.data.remote.PatchProcurementRequest
import com.ashapps.convene.data.remote.ProcurementApi
import com.ashapps.convene.data.remote.PosterCommentRequest
import com.ashapps.convene.data.remote.PresignBillRequest
import com.ashapps.convene.data.remote.RejectPosterRequest
import com.ashapps.convene.data.remote.StageAssigneeDto
import com.ashapps.convene.data.remote.SubmitProcurementRequest
import com.ashapps.convene.data.remote.requireDirectUploadSize
import com.ashapps.convene.data.remote.toFinanceBill
import com.ashapps.convene.data.remote.toFinanceComment
import com.ashapps.convene.data.remote.toFinanceProcurement
import com.ashapps.convene.data.remote.toFinanceTimelineEvent
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FinanceService {
    suspend fun fetchProcurements(): List<FinanceProcurement>
    suspend fun fetchSummary(): ProcurementSummary
    suspend fun dispatch(id: UUID, amountCents: Long): FinanceProcurement
    suspend fun undispatch(id: UUID, amountCents: Long): FinanceProcurement
    suspend fun fetchProcurement(id: UUID): FinanceProcurement
    suspend fun fetchBills(): List<FinanceBill>
    suspend fun fetchBill(id: UUID): FinanceBill
    suspend fun createProcurement(draft: ProcurementDraft): FinanceProcurement
    suspend fun updateProcurement(id: UUID, draft: ProcurementDraft): FinanceProcurement
    suspend fun submitProcurement(id: UUID, assignees: List<StageAssignee>, optionalReviewerIds: List<UUID> = emptyList()): FinanceProcurement
    suspend fun approveProcurement(id: UUID): FinanceProcurement
    suspend fun rejectProcurement(id: UUID, reason: String): FinanceProcurement
    suspend fun cancelProcurement(id: UUID): FinanceProcurement
    suspend fun addProcurementComment(id: UUID, body: String, authorName: String = ""): FinanceComment
    suspend fun removeProcurementComment(procurementId: UUID, commentId: UUID)
    suspend fun fetchProcurementTimeline(id: UUID): List<FinanceTimelineEvent>
    suspend fun uploadBill(draft: BillUploadDraft): FinanceBill
    suspend fun submitBill(id: UUID, assignees: List<StageAssignee>, optionalReviewerIds: List<UUID> = emptyList()): FinanceBill
    suspend fun approveBill(id: UUID): FinanceBill
    suspend fun rejectBill(id: UUID, reason: String): FinanceBill
    suspend fun deleteBill(id: UUID)
    suspend fun listBillVersions(lineageId: UUID): List<FinanceBill>
    suspend fun replaceBillFile(draft: BillFileReplaceDraft): FinanceBill

    /** Mock-only / legacy — HTTP bills are file uploads, not metadata editors. */
    suspend fun createBill(draft: BillDraft)
    suspend fun updateBill(id: UUID, draft: BillDraft)
    suspend fun cancelBill(id: UUID)
    suspend fun updateProcurementStatus(id: UUID, status: FinanceWorkflowStatus)
    suspend fun editProcurementComment(procurementId: UUID, commentId: UUID, body: String): FinanceComment
}

@Singleton
class HttpFinanceService @Inject constructor(
    private val procurementApi: ProcurementApi,
    private val api: ApiHandler,
    private val objectStore: ObjectStoreUploader,
) : FinanceService {

    override suspend fun fetchProcurements(): List<FinanceProcurement> = api.runCatching {
        api.unwrap(procurementApi.list()).map { it.toFinanceProcurement() }
    }

    override suspend fun fetchSummary(): ProcurementSummary = api.runCatching {
        val dto = api.unwrap(procurementApi.summary())
        ProcurementSummary(
            incomeRupees = dto.incomeRupees,
            availableRupees = dto.availableRupees,
            pendingDispatchRupees = dto.pendingDispatchRupees,
            dispatchedRupees = dto.dispatchedRupees,
        )
    }

    override suspend fun dispatch(id: UUID, amountCents: Long): FinanceProcurement = api.runCatching {
        api.unwrap(
            procurementApi.dispatch(id.toString(), DispatchAmountRequest(amountCents)),
        ).toFinanceProcurement()
    }

    override suspend fun undispatch(id: UUID, amountCents: Long): FinanceProcurement = api.runCatching {
        api.unwrap(
            procurementApi.undispatch(id.toString(), DispatchAmountRequest(amountCents)),
        ).toFinanceProcurement()
    }

    override suspend fun fetchProcurement(id: UUID): FinanceProcurement = api.runCatching {
        val detail = api.unwrap(procurementApi.get(id.toString())).toFinanceProcurement()
        val comments = runCatching {
            api.unwrap(procurementApi.listComments(id.toString())).map { it.toFinanceComment() }
        }.getOrDefault(detail.comments)
        detail.copy(comments = comments.ifEmpty { detail.comments })
    }

    override suspend fun fetchBills(): List<FinanceBill> = api.runCatching {
        fetchProcurements().flatMap { it.bills }
    }

    override suspend fun fetchBill(id: UUID): FinanceBill = api.runCatching {
        api.unwrap(procurementApi.getBill(id.toString())).toFinanceBill()
    }

    override suspend fun createProcurement(draft: ProcurementDraft): FinanceProcurement = api.runCatching {
        require(draft.title.isNotBlank()) { "Title is required." }
        require(draft.verticalOrgId.isNotBlank()) { "Vertical org is required." }
        api.unwrap(
            procurementApi.create(
                CreateProcurementRequest(
                    verticalOrgId = draft.verticalOrgId,
                    title = draft.title.trim(),
                    description = draft.description.trim().ifBlank { null },
                    amountCents = draft.amountCents,
                    venueId = draft.venueId?.toString(),
                    eventId = draft.eventId?.toString(),
                ),
            ),
        ).toFinanceProcurement()
    }

    override suspend fun updateProcurement(id: UUID, draft: ProcurementDraft): FinanceProcurement = api.runCatching {
        require(draft.title.isNotBlank()) { "Title is required." }
        api.unwrap(
            procurementApi.update(
                id = id.toString(),
                body = PatchProcurementRequest(
                    title = draft.title.trim(),
                    description = draft.description.trim().ifBlank { null },
                    amountCents = draft.amountCents,
                    venueId = draft.venueId?.toString(),
                    eventId = draft.eventId?.toString(),
                ),
            ),
        ).toFinanceProcurement()
    }

    override suspend fun submitProcurement(
        id: UUID,
        assignees: List<StageAssignee>,
        optionalReviewerIds: List<UUID>,
    ): FinanceProcurement = api.runCatching {
        api.unwrap(
            procurementApi.submit(id.toString(), assignees.toSubmitBody(optionalReviewerIds)),
        ).toFinanceProcurement()
    }

    override suspend fun approveProcurement(id: UUID): FinanceProcurement = api.runCatching {
        api.unwrap(procurementApi.approve(id.toString())).toFinanceProcurement()
    }

    override suspend fun rejectProcurement(id: UUID, reason: String): FinanceProcurement = api.runCatching {
        require(reason.isNotBlank()) { "Rejection reason is required." }
        api.unwrap(
            procurementApi.reject(id.toString(), RejectPosterRequest(reason.trim())),
        ).toFinanceProcurement()
    }

    override suspend fun cancelProcurement(id: UUID): FinanceProcurement = api.runCatching {
        api.unwrap(procurementApi.cancel(id.toString())).toFinanceProcurement()
    }

    override suspend fun addProcurementComment(id: UUID, body: String, authorName: String): FinanceComment =
        api.runCatching {
            require(body.isNotBlank()) { "Comment is required." }
            api.unwrap(
                procurementApi.addComment(id.toString(), PosterCommentRequest(body.trim())),
            ).toFinanceComment()
        }

    override suspend fun removeProcurementComment(procurementId: UUID, commentId: UUID) {
        api.runCatching {
            api.unwrap(
                procurementApi.deleteComment(procurementId.toString(), commentId.toString()),
            )
            Unit
        }
    }

    override suspend fun fetchProcurementTimeline(id: UUID): List<FinanceTimelineEvent> = api.runCatching {
        api.unwrap(procurementApi.timeline(id.toString())).map { it.toFinanceTimelineEvent() }
    }

    override suspend fun uploadBill(draft: BillUploadDraft): FinanceBill = api.runCatching {
        requireDirectUploadSize(draft.bytes)
        val fileType = draft.mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
        val procurementId = draft.procurementId.toString()
        val presign = api.unwrap(
            procurementApi.presignBill(
                id = procurementId,
                body = PresignBillRequest(
                    fileName = draft.fileName,
                    fileType = fileType,
                    amountCents = draft.amountCents,
                ),
            ),
        )
        objectStore.put(
            url = presign.url,
            headers = presign.headers,
            bytes = draft.bytes,
            fallbackContentType = fileType,
        )
        api.unwrap(
            procurementApi.confirmBill(
                id = procurementId,
                body = ConfirmBillRequest(
                    billId = presign.billId,
                    fileName = draft.fileName,
                    fileType = fileType,
                    amountCents = draft.amountCents,
                ),
            ),
        ).toFinanceBill()
    }

    override suspend fun submitBill(
        id: UUID,
        assignees: List<StageAssignee>,
        optionalReviewerIds: List<UUID>,
    ): FinanceBill = api.runCatching {
        api.unwrap(
            procurementApi.submitBill(id.toString(), assignees.toSubmitBody(optionalReviewerIds)),
        ).toFinanceBill()
    }

    override suspend fun approveBill(id: UUID): FinanceBill = api.runCatching {
        api.unwrap(procurementApi.approveBill(id.toString())).toFinanceBill()
    }

    override suspend fun rejectBill(id: UUID, reason: String): FinanceBill = api.runCatching {
        require(reason.isNotBlank()) { "Rejection reason is required." }
        api.unwrap(
            procurementApi.rejectBill(id.toString(), RejectPosterRequest(reason.trim())),
        ).toFinanceBill()
    }

    override suspend fun deleteBill(id: UUID) {
        api.runCatching {
            api.unwrap(procurementApi.deleteBill(id.toString()))
            Unit
        }
    }

    override suspend fun listBillVersions(lineageId: UUID): List<FinanceBill> = api.runCatching {
        api.unwrap(procurementApi.listBillVersions(lineageId.toString())).map { it.toFinanceBill() }
    }

    override suspend fun replaceBillFile(draft: BillFileReplaceDraft): FinanceBill = api.runCatching {
        requireDirectUploadSize(draft.bytes)
        val fileType = draft.mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
        val lineageId = draft.lineageId.toString()
        val presign = api.unwrap(
            procurementApi.presignBillFile(
                lineageId = lineageId,
                body = PresignBillRequest(
                    fileName = draft.fileName,
                    fileType = fileType,
                ),
            ),
        )
        objectStore.put(
            url = presign.url,
            headers = presign.headers,
            bytes = draft.bytes,
            fallbackContentType = fileType,
        )
        api.unwrap(
            procurementApi.confirmBillFile(
                lineageId = lineageId,
                body = ConfirmBillRequest(
                    billId = presign.billId,
                    fileName = draft.fileName,
                    fileType = fileType,
                ),
            ),
        ).toFinanceBill()
    }

    override suspend fun createBill(draft: BillDraft) {
        error("HTTP bills require uploadBill(BillUploadDraft).")
    }

    override suspend fun updateBill(id: UUID, draft: BillDraft) {
        error("HTTP bills cannot be edited as metadata; re-upload or use workflow actions.")
    }

    override suspend fun cancelBill(id: UUID) {
        deleteBill(id)
    }

    override suspend fun updateProcurementStatus(id: UUID, status: FinanceWorkflowStatus) {
        when (status) {
            FinanceWorkflowStatus.APPROVED -> approveProcurement(id)
            FinanceWorkflowStatus.REJECTED -> rejectProcurement(id, "Rejected")
            FinanceWorkflowStatus.CANCELLED -> cancelProcurement(id)
            FinanceWorkflowStatus.IN_REVIEW -> error("Use submitProcurement with stage assignees.")
            FinanceWorkflowStatus.DRAFT -> error("Cannot revert to DRAFT.")
        }
    }

    override suspend fun editProcurementComment(procurementId: UUID, commentId: UUID, body: String): FinanceComment {
        error("Procurement comments cannot be edited over HTTP; delete and re-add.")
    }

    private fun List<StageAssignee>.toSubmitBody(optionalReviewerIds: List<UUID>) =
        SubmitProcurementRequest(
            stageAssignees = map { StageAssigneeDto(it.stage, it.userId.toString()) },
            optionalReviewerIds = optionalReviewerIds.map { it.toString() }.ifEmpty { null },
        )
}

@Singleton
class MockFinanceService @Inject constructor() : FinanceService {
    private val lock = Mutex()
    private val now = System.currentTimeMillis()
    private val lightingId = UUID.fromString("FA000001-0000-4000-8000-000000000001")
    private val cateringId = UUID.fromString("FA000002-0000-4000-8000-000000000002")
    private val signageId = UUID.fromString("FA000003-0000-4000-8000-000000000003")
    private val bill1 = UUID.fromString("FB000001-0000-4000-8000-000000000001")
    private val bill2 = UUID.fromString("FB000002-0000-4000-8000-000000000002")
    private val hallOrg = "0198c2d1-0000-7000-8000-000000000001"

    private val procurements = mutableListOf(
        FinanceProcurement(
            id = lightingId,
            title = "Main stage lighting",
            purpose = "Lighting rig and control desk for the closing ceremony.",
            verticalOrgId = hallOrg,
            category = "Hall",
            venueName = "Grand Auditorium",
            requestedBy = "Ananya Rao",
            vendorName = "Lotus Event Rentals",
            amount = Money(18_750_000),
            status = FinanceWorkflowStatus.IN_REVIEW,
            neededBy = now + 3 * 86_400_000,
            comments = listOf(FinanceComment(authorName = "Finance Desk", body = "Vendor quote attached offline.")),
            timeline = listOf(
                FinanceTimelineEvent("Created", "Procurement request opened"),
                FinanceTimelineEvent("Sent for approval", "Waiting on finance lead"),
            ),
            linkedBillIds = listOf(bill1),
            bills = listOf(
                FinanceBill(
                    id = bill1,
                    procurementId = lightingId,
                    billNumber = "INV-2026-041",
                    fileName = "INV-2026-041.pdf",
                    vendorName = "Lotus Event Rentals",
                    amount = Money(18_750_000),
                    status = BillStatus.IN_REVIEW,
                ),
            ),
        ),
        FinanceProcurement(
            id = cateringId,
            title = "Volunteer catering",
            purpose = "Lunch and refreshments for 240 volunteers.",
            verticalOrgId = "0198c2d1-0000-7000-8000-000000000007",
            category = "Food",
            venueName = "Convention Centre",
            requestedBy = "Rahul Menon",
            vendorName = "Saffron Kitchens",
            amount = Money(8_420_000),
            status = FinanceWorkflowStatus.APPROVED,
            settlement = FinanceSettlement.PENDING_DISPATCH,
            pendingDispatchCents = 8_420_000,
            linkedBillIds = listOf(bill2),
            bills = listOf(
                FinanceBill(
                    id = bill2,
                    procurementId = cateringId,
                    billNumber = "CAT-7782",
                    fileName = "CAT-7782.pdf",
                    vendorName = "Saffron Kitchens",
                    amount = Money(8_420_000),
                    status = BillStatus.APPROVED,
                ),
            ),
        ),
        FinanceProcurement(
            id = signageId,
            title = "Directional signage",
            purpose = "Weatherproof wayfinding signs.",
            verticalOrgId = "0198c2d1-0000-7000-8000-000000000005",
            category = "Design",
            venueName = "All venues",
            requestedBy = "Meera Shah",
            vendorName = "Northstar Prints",
            amount = Money(3_680_000),
            status = FinanceWorkflowStatus.REJECTED,
        ),
    )

    private val bills: MutableList<FinanceBill>
        get() = procurements.flatMap { it.bills }.toMutableList()

    override suspend fun fetchProcurements() = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        procurements.toList()
    }

    override suspend fun fetchSummary() = lock.withLock {
        DebugMockLatency.maybeDelay(120)
        val pending = procurements.sumOf { it.pendingDispatchCents ?: 0L }
        val dispatched = procurements.sumOf { it.dispatchedCents ?: 0L }
        val income = 2_500_000L
        ProcurementSummary(
            incomeRupees = income,
            availableRupees = income - dispatched / 100,
            pendingDispatchRupees = pending / 100,
            dispatchedRupees = dispatched / 100,
        )
    }

    override suspend fun dispatch(id: UUID, amountCents: Long) = lock.withLock {
        require(amountCents > 0)
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = procurements[index]
        check(current.status == FinanceWorkflowStatus.APPROVED)
        val amount = current.amount.paise
        val marked = current.dispatchedCents ?: 0L
        check(current.settlement != FinanceSettlement.DISPATCHED && marked < amount)
        val next = (marked + amountCents).coerceAtMost(amount)
        val updated = current.copy(
            dispatchedCents = next,
            pendingDispatchCents = amount - next,
            settlement = if (next >= amount) FinanceSettlement.DISPATCHED else FinanceSettlement.PARTIALLY_DISPATCHED,
            timeline = current.timeline + FinanceTimelineEvent("Dispatched", "₹${next / 100}"),
        )
        procurements[index] = updated
        updated
    }

    override suspend fun undispatch(id: UUID, amountCents: Long) = lock.withLock {
        require(amountCents > 0)
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = procurements[index]
        val amount = current.amount.paise
        val marked = current.dispatchedCents ?: 0L
        check(marked > 0 && amountCents <= marked)
        val next = marked - amountCents
        val settlement = when {
            next <= 0L -> FinanceSettlement.PENDING_DISPATCH
            next >= amount -> FinanceSettlement.DISPATCHED
            else -> FinanceSettlement.PARTIALLY_DISPATCHED
        }
        val updated = current.copy(
            dispatchedCents = next.takeIf { it > 0 },
            pendingDispatchCents = if (settlement == FinanceSettlement.DISPATCHED) 0 else amount - next,
            settlement = settlement,
            timeline = current.timeline + FinanceTimelineEvent("Undispatched", "₹${amountCents / 100}"),
        )
        procurements[index] = updated
        updated
    }

    override suspend fun fetchProcurement(id: UUID) = lock.withLock {
        procurements.first { it.id == id }
    }

    override suspend fun fetchBills() = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        procurements.flatMap { it.bills }
    }

    override suspend fun fetchBill(id: UUID) = lock.withLock {
        procurements.flatMap { it.bills }.first { it.id == id }
    }

    override suspend fun createProcurement(draft: ProcurementDraft) = lock.withLock {
        require(draft.title.isNotBlank())
        val created = FinanceProcurement(
            id = UUID.randomUUID(),
            title = draft.title.trim(),
            purpose = draft.description.trim(),
            verticalOrgId = draft.verticalOrgId,
            venueId = draft.venueId,
            eventId = draft.eventId,
            venueName = draft.venueName,
            eventName = draft.eventName,
            amount = Money.fromCents(draft.amountCents),
            status = FinanceWorkflowStatus.DRAFT,
            timeline = listOf(FinanceTimelineEvent("Created")),
            requestedBy = "You",
        )
        procurements += created
        created
    }

    override suspend fun updateProcurement(id: UUID, draft: ProcurementDraft) = lock.withLock {
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val current = procurements[index]
        check(current.status == FinanceWorkflowStatus.DRAFT)
        val updated = current.copy(
            title = draft.title.trim(),
            purpose = draft.description.trim(),
            amount = Money.fromCents(draft.amountCents),
            venueId = draft.venueId,
            eventId = draft.eventId,
            venueName = draft.venueName,
            eventName = draft.eventName,
        )
        procurements[index] = updated
        updated
    }

    override suspend fun submitProcurement(
        id: UUID,
        assignees: List<StageAssignee>,
        optionalReviewerIds: List<UUID>,
    ) = lock.withLock {
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val updated = procurements[index].copy(
            status = FinanceWorkflowStatus.IN_REVIEW,
            timeline = procurements[index].timeline + FinanceTimelineEvent("Sent for approval"),
        )
        procurements[index] = updated
        updated
    }

    override suspend fun approveProcurement(id: UUID) = updateStatusLocked(id, FinanceWorkflowStatus.APPROVED, "Approved")

    override suspend fun rejectProcurement(id: UUID, reason: String) = lock.withLock {
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val updated = procurements[index].copy(
            status = FinanceWorkflowStatus.REJECTED,
            rejectionReason = reason,
            timeline = procurements[index].timeline + FinanceTimelineEvent("Rejected", reason),
        )
        procurements[index] = updated
        updated
    }

    override suspend fun cancelProcurement(id: UUID) =
        updateStatusLocked(id, FinanceWorkflowStatus.CANCELLED, "Cancelled")

    override suspend fun addProcurementComment(id: UUID, body: String, authorName: String) = lock.withLock {
        require(body.isNotBlank())
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val comment = FinanceComment(authorName = authorName.ifBlank { "Finance Desk" }, body = body.trim())
        val current = procurements[index]
        procurements[index] = current.copy(
            comments = current.comments + comment,
            timeline = current.timeline + FinanceTimelineEvent("Comment added"),
        )
        comment
    }

    override suspend fun removeProcurementComment(procurementId: UUID, commentId: UUID) = lock.withLock {
        val pIndex = procurements.indexOfFirst { it.id == procurementId }.also { check(it >= 0) }
        val current = procurements[pIndex]
        procurements[pIndex] = current.copy(comments = current.comments.filterNot { it.id == commentId })
    }

    override suspend fun fetchProcurementTimeline(id: UUID) = lock.withLock {
        procurements.first { it.id == id }.timeline
    }

    override suspend fun uploadBill(draft: BillUploadDraft) = lock.withLock {
        val index = procurements.indexOfFirst { it.id == draft.procurementId }.also { check(it >= 0) }
        val bill = FinanceBill(
            procurementId = draft.procurementId,
            billNumber = draft.fileName,
            fileName = draft.fileName,
            mimeType = draft.mimeType,
            amount = Money.fromCents(draft.amountCents),
            status = BillStatus.DRAFT,
        )
        val current = procurements[index]
        procurements[index] = current.copy(
            bills = current.bills + bill,
            linkedBillIds = current.linkedBillIds + bill.id,
            timeline = current.timeline + FinanceTimelineEvent("Bill linked", draft.fileName),
        )
        bill
    }

    override suspend fun submitBill(id: UUID, assignees: List<StageAssignee>, optionalReviewerIds: List<UUID>) =
        updateBillStatusLocked(id, BillStatus.IN_REVIEW)

    override suspend fun approveBill(id: UUID) = updateBillStatusLocked(id, BillStatus.APPROVED)

    override suspend fun rejectBill(id: UUID, reason: String) = updateBillStatusLocked(id, BillStatus.REJECTED)

    override suspend fun deleteBill(id: UUID) = lock.withLock {
        val pIndex = procurements.indexOfFirst { p -> p.bills.any { it.id == id } }.also { check(it >= 0) }
        val current = procurements[pIndex]
        procurements[pIndex] = current.copy(
            bills = current.bills.filterNot { it.id == id },
            linkedBillIds = current.linkedBillIds.filterNot { it == id },
        )
    }

    override suspend fun listBillVersions(lineageId: UUID): List<FinanceBill> = lock.withLock {
        procurements.flatMap { it.bills }
            .filter { (it.lineageId ?: it.id) == lineageId }
            .sortedByDescending { it.version }
    }

    override suspend fun replaceBillFile(draft: BillFileReplaceDraft): FinanceBill = lock.withLock {
        val pIndex = procurements.indexOfFirst { p ->
            p.bills.any { (it.lineageId ?: it.id) == draft.lineageId }
        }.also { check(it >= 0) }
        val current = procurements[pIndex]
        val head = current.bills.first { (it.lineageId ?: it.id) == draft.lineageId }
        val next = head.copy(
            id = UUID.randomUUID(),
            lineageId = draft.lineageId,
            version = head.version + 1,
            billNumber = draft.fileName,
            fileName = draft.fileName,
            mimeType = draft.mimeType,
            status = BillStatus.DRAFT,
            issuedAt = System.currentTimeMillis(),
            dueAt = System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000,
        )
        procurements[pIndex] = current.copy(
            bills = current.bills.map { if (it.id == head.id) next else it } +
                if (current.bills.any { it.id == head.id }) emptyList() else listOf(next),
            linkedBillIds = current.linkedBillIds.map { if (it == head.id) next.id else it },
            timeline = current.timeline + FinanceTimelineEvent("Bill file replaced", draft.fileName),
        )
        next
    }

    override suspend fun createBill(draft: BillDraft) = lock.withLock {
        val pid = draft.procurementId ?: return@withLock
        uploadBill(
            BillUploadDraft(
                procurementId = pid,
                bytes = ByteArray(0),
                fileName = draft.billNumber,
                mimeType = "application/pdf",
                amountCents = draft.amount.paise,
            ),
        )
        Unit
    }

    override suspend fun updateBill(id: UUID, draft: BillDraft) = lock.withLock {
        mutateBill(id) {
            it.copy(
                billNumber = draft.billNumber.trim(),
                fileName = draft.billNumber.trim(),
                vendorName = draft.vendorName.trim(),
                amount = draft.amount,
                status = draft.status,
                notes = draft.notes.trim(),
            )
        }
        Unit
    }

    override suspend fun cancelBill(id: UUID) {
        updateBillStatusLocked(id, BillStatus.CANCELLED)
    }

    override suspend fun updateProcurementStatus(id: UUID, status: FinanceWorkflowStatus) = when (status) {
        FinanceWorkflowStatus.IN_REVIEW -> submitProcurement(id, emptyList())
        FinanceWorkflowStatus.APPROVED -> approveProcurement(id)
        FinanceWorkflowStatus.REJECTED -> rejectProcurement(id, "Rejected")
        FinanceWorkflowStatus.CANCELLED -> cancelProcurement(id)
        FinanceWorkflowStatus.DRAFT -> error("Invalid")
    }.let { }

    override suspend fun editProcurementComment(procurementId: UUID, commentId: UUID, body: String) = lock.withLock {
        require(body.isNotBlank())
        val pIndex = procurements.indexOfFirst { it.id == procurementId }.also { check(it >= 0) }
        val current = procurements[pIndex]
        val comments = current.comments.toMutableList()
        val cIndex = comments.indexOfFirst { it.id == commentId }.also { check(it >= 0) }
        val updated = comments[cIndex].copy(body = body.trim(), version = comments[cIndex].version + 1, updatedAt = System.currentTimeMillis())
        comments[cIndex] = updated
        procurements[pIndex] = current.copy(comments = comments)
        updated
    }

    private suspend fun updateStatusLocked(id: UUID, status: FinanceWorkflowStatus, title: String) = lock.withLock {
        val index = procurements.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val updated = procurements[index].copy(
            status = status,
            timeline = procurements[index].timeline + FinanceTimelineEvent(title),
        )
        procurements[index] = updated
        updated
    }

    private suspend fun updateBillStatusLocked(id: UUID, status: BillStatus) = lock.withLock {
        mutateBill(id) { it.copy(status = status) }
    }

    private fun mutateBill(id: UUID, transform: (FinanceBill) -> FinanceBill): FinanceBill {
        val pIndex = procurements.indexOfFirst { p -> p.bills.any { it.id == id } }.also { check(it >= 0) }
        val current = procurements[pIndex]
        var updatedBill: FinanceBill? = null
        val bills = current.bills.map {
            if (it.id == id) transform(it).also { b -> updatedBill = b } else it
        }
        procurements[pIndex] = current.copy(bills = bills)
        return updatedBill!!
    }
}
