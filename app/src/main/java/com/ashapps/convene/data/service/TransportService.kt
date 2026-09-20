package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface TransportService {
    suspend fun fetchTransportTasks(): List<CabTask>
    suspend fun fetchTransportTask(id: UUID): CabTask
    suspend fun submitCabRequest(draft: CabRequestDraft): CabCreateResult
    suspend fun createAndAllot(draft: CabRequestDraft, assignment: TransportFleetAssignment): CabCreateResult
    suspend fun assignFleet(taskId: UUID, assignment: TransportFleetAssignment)
    suspend fun clearAllotment(taskId: UUID)
    suspend fun completeRequest(taskId: UUID)
    suspend fun cancelRequest(taskId: UUID, reason: String?)
    /** Re-open a cancelled request as NEW (fleet cleared). */
    suspend fun reopenAsNew(taskId: UUID)
    /** Re-open a cancelled request as ALLOTTED (keeps fleet if present). */
    suspend fun reopenAsAllotted(taskId: UUID)
}
@Singleton
class MockTransportService @Inject constructor() : TransportService {
    private val lock = Mutex()
    private val tasks = mutableListOf(
        CabTask(
            uuid("C1000001-0000-4000-8000-000000000001"),
            "Cab request — Meera S.",
            "VIP guest — placard at arrivals",
            guestName = "Meera S.",
            guestEmail = "meera@example.com",
            pickupLocation = PickupLocation.AIRPORT,
            expectedAt = System.currentTimeMillis() + 3_600_000,
        ),
        CabTask(
            uuid("C1000002-0000-4000-8000-000000000002"),
            "Cab request — Ravi K.",
            guestName = "Ravi K.",
            guestEmail = "ravi@example.com",
            pickupLocation = PickupLocation.RAILWAY_STATION,
            expectedAt = System.currentTimeMillis() + 7_200_000,
            status = TransportRequestStatus.ALLOTTED,
            fleet = TransportFleetAssignment("TN 09 AB 1234", "Kumar", "+91 98765 43210", "Innova"),
        ),
        CabTask(
            uuid("C1000004-0000-4000-8000-000000000004"),
            "Cab request — Prof. Iyer",
            guestName = "Prof. Iyer",
            guestEmail = "iyer@example.com",
            pickupLocation = PickupLocation.AIRPORT,
            expectedAt = System.currentTimeMillis() - 14_400_000,
            status = TransportRequestStatus.DONE,
        ),
    )
    override suspend fun fetchTransportTasks() = lock.withLock { DebugMockLatency.maybeDelay(400); tasks.toList() }
    override suspend fun fetchTransportTask(id: UUID) = lock.withLock { tasks.first { it.id == id } }
    override suspend fun submitCabRequest(draft: CabRequestDraft) = lock.withLock {
        require(draft.guestEmail.isNotBlank()) { "Guest email is required." }
        tasks += CabTask(
            title = "Cab request — ${draft.guestName}",
            notes = draft.notes,
            guestName = draft.guestName,
            guestEmail = draft.guestEmail.trim().lowercase(),
            pickupLocation = draft.pickupLocation,
            expectedAt = draft.expectedAt,
            pickupMapsUrl = draft.pickupMapsUrl,
        )
        CabCreateResult(provisionalPassword = "mock-temp-pass")
    }
    override suspend fun createAndAllot(draft: CabRequestDraft, assignment: TransportFleetAssignment) = lock.withLock {
        require(draft.guestEmail.isNotBlank()) { "Guest email is required." }
        tasks += CabTask(
            title = "Cab request — ${draft.guestName}",
            notes = draft.notes,
            guestName = draft.guestName,
            guestEmail = draft.guestEmail.trim().lowercase(),
            pickupLocation = draft.pickupLocation,
            expectedAt = draft.expectedAt,
            pickupMapsUrl = draft.pickupMapsUrl,
            status = TransportRequestStatus.ALLOTTED,
            fleet = assignment,
        )
        CabCreateResult(provisionalPassword = "mock-temp-pass")
    }
    override suspend fun assignFleet(taskId: UUID, assignment: TransportFleetAssignment) = mutate(taskId) {
        require(
            it.status == TransportRequestStatus.NEW ||
                it.status == TransportRequestStatus.ALLOTTED ||
                it.status == TransportRequestStatus.CANCELLED,
        )
        it.copy(
            status = TransportRequestStatus.ALLOTTED,
            fleet = assignment,
            cancellationReason = null,
        )
    }

    override suspend fun clearAllotment(taskId: UUID) = mutate(taskId) {
        require(it.status == TransportRequestStatus.ALLOTTED)
        it.copy(status = TransportRequestStatus.NEW, fleet = null, cancellationReason = null)
    }

    override suspend fun completeRequest(taskId: UUID) = mutate(taskId) {
        require(it.status == TransportRequestStatus.ALLOTTED); it.copy(status = TransportRequestStatus.DONE)
    }
    override suspend fun cancelRequest(taskId: UUID, reason: String?) = mutate(taskId) {
        require(it.status == TransportRequestStatus.NEW || it.status == TransportRequestStatus.ALLOTTED)
        it.copy(status = TransportRequestStatus.CANCELLED, cancellationReason = reason)
    }

    override suspend fun reopenAsNew(taskId: UUID) = mutate(taskId) {
        require(it.status == TransportRequestStatus.CANCELLED)
        it.copy(status = TransportRequestStatus.NEW, fleet = null, cancellationReason = null)
    }

    override suspend fun reopenAsAllotted(taskId: UUID) = mutate(taskId) {
        require(it.status == TransportRequestStatus.CANCELLED)
        require(it.fleet != null) { "No fleet to restore — allot again." }
        it.copy(status = TransportRequestStatus.ALLOTTED, cancellationReason = null)
    }

    private suspend fun mutate(id: UUID, block: (CabTask) -> CabTask) = lock.withLock {
        val index = tasks.indexOfFirst { it.id == id }; check(index >= 0); tasks[index] = block(tasks[index])
    }
}
