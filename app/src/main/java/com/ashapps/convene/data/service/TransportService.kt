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
    suspend fun submitCabRequest(draft: CabRequestDraft)
    suspend fun createAndAllot(draft: CabRequestDraft, assignment: TransportFleetAssignment)
    suspend fun assignFleet(taskId: UUID, assignment: TransportFleetAssignment)
    suspend fun completeRequest(taskId: UUID)
    suspend fun cancelRequest(taskId: UUID, reason: String?)
}
@Singleton
class MockTransportService @Inject constructor() : TransportService {
    private val lock = Mutex()
    private val tasks = mutableListOf(
        CabTask(uuid("C1000001-0000-4000-8000-000000000001"), "Cab request — Meera S.", "VIP guest — placard at arrivals", PickupLocation.AIRPORT, System.currentTimeMillis() + 3_600_000),
        CabTask(uuid("C1000002-0000-4000-8000-000000000002"), "Cab request — Ravi K.", pickupLocation = PickupLocation.RAILWAY_STATION, expectedAt = System.currentTimeMillis() + 7_200_000, status = TransportRequestStatus.ALLOTTED, fleet = TransportFleetAssignment("TN 09 AB 1234", "Kumar", "+91 98765 43210", "Innova")),
        CabTask(uuid("C1000004-0000-4000-8000-000000000004"), "Cab request — Prof. Iyer", pickupLocation = PickupLocation.AIRPORT, expectedAt = System.currentTimeMillis() - 14_400_000, status = TransportRequestStatus.DONE),
    )
    override suspend fun fetchTransportTasks() = lock.withLock { DebugMockLatency.maybeDelay(400); tasks.toList() }
    override suspend fun fetchTransportTask(id: UUID) = lock.withLock { tasks.first { it.id == id } }
    override suspend fun submitCabRequest(draft: CabRequestDraft) = lock.withLock {
        tasks += CabTask(title = "Cab request — ${draft.guestName}", notes = draft.notes, pickupLocation = draft.pickupLocation, expectedAt = draft.expectedAt)
    }
    override suspend fun createAndAllot(draft: CabRequestDraft, assignment: TransportFleetAssignment) = lock.withLock {
        tasks += CabTask(
            title = "Cab request — ${draft.guestName}",
            notes = draft.notes,
            pickupLocation = draft.pickupLocation,
            expectedAt = draft.expectedAt,
            status = TransportRequestStatus.ALLOTTED,
            fleet = assignment,
        )
    }
    override suspend fun assignFleet(taskId: UUID, assignment: TransportFleetAssignment) = mutate(taskId) { it.copy(status = TransportRequestStatus.ALLOTTED, fleet = assignment) }
    override suspend fun completeRequest(taskId: UUID) = mutate(taskId) {
        require(it.status == TransportRequestStatus.ALLOTTED); it.copy(status = TransportRequestStatus.DONE)
    }
    override suspend fun cancelRequest(taskId: UUID, reason: String?) = mutate(taskId) {
        require(it.status == TransportRequestStatus.NEW || it.status == TransportRequestStatus.ALLOTTED)
        it.copy(status = TransportRequestStatus.CANCELLED, cancellationReason = reason)
    }
    private suspend fun mutate(id: UUID, block: (CabTask) -> CabTask) = lock.withLock {
        val index = tasks.indexOfFirst { it.id == id }; check(index >= 0); tasks[index] = block(tasks[index])
    }
}
