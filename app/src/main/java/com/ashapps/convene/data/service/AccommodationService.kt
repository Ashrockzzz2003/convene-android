package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface AccommodationService {
    suspend fun fetchPools(): List<AccommodationPool>
    suspend fun fetchPool(id: UUID): AccommodationPool
    suspend fun fetchMyStatus(): SelfAccommodationStatus
    suspend fun requestStay()
    suspend fun saveRoom(poolId: UUID, room: AccommodationRoom)
    suspend fun deleteRoom(poolId: UUID, roomId: UUID)
    suspend fun assignGuest(poolId: UUID, roomId: UUID, guest: AccommodationGuest, notes: String? = null)
    suspend fun unassign(poolId: UUID, roomId: UUID, allotmentId: UUID)
}
@Singleton
class MockAccommodationService @Inject constructor() : AccommodationService {
    private val lock = Mutex()
    private val guest = AccommodationGuest(uuid("AC300001-0000-4000-8000-000000000001"), "Ananya Rao", "ananya@example.com", "+91 98765 10001")
    private val pools = mutableListOf(
        AccommodationPool(uuid("AC100001-0000-4000-8000-000000000001"), "North Residency", "North campus · Gate 2", AccommodationPoolStatus.FILLING_FAST, "Two twin beds remain available", listOf(
            AccommodationRoom(uuid("AC200001-0000-4000-8000-000000000001"), "N-101", "Ground floor", AccommodationRoomType.TWIN, 2, "Near reception", listOf(RoomAllotment(guest = guest))),
            AccommodationRoom(uuid("AC200002-0000-4000-8000-000000000002"), "N-102", "Ground floor", AccommodationRoomType.TWIN, 2),
        )),
        AccommodationPool(uuid("AC100002-0000-4000-8000-000000000002"), "Garden Guest House", "East garden · Block C", AccommodationPoolStatus.READY, "All rooms inspected and ready", listOf(
            AccommodationRoom(uuid("AC200003-0000-4000-8000-000000000003"), "G-201", "First floor", AccommodationRoomType.SUITE, 2),
        )),
    )
    private var myStatus = SelfAccommodationStatus(SelfAccommodationState.ALLOTTED, "North Residency", "N-101")
    override suspend fun fetchPools() = lock.withLock { DebugMockLatency.maybeDelay(180); pools.toList() }
    override suspend fun fetchPool(id: UUID) = fetchPools().first { it.id == id }
    override suspend fun fetchMyStatus() = lock.withLock { DebugMockLatency.maybeDelay(120); myStatus }
    override suspend fun requestStay() = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        myStatus = SelfAccommodationStatus(SelfAccommodationState.REQUESTED)
    }
    override suspend fun saveRoom(poolId: UUID, room: AccommodationRoom) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val poolIndex = pools.indexOfFirst { it.id == poolId }.also { check(it >= 0) }
        val rooms = pools[poolIndex].rooms.toMutableList()
        val roomIndex = rooms.indexOfFirst { it.id == room.id }
        if (roomIndex < 0) rooms += room else rooms[roomIndex] = room.copy(allotments = rooms[roomIndex].allotments)
        pools[poolIndex] = pools[poolIndex].copy(rooms = rooms, latestStatus = "Room ${room.number} saved")
    }
    override suspend fun deleteRoom(poolId: UUID, roomId: UUID) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val poolIndex = pools.indexOfFirst { it.id == poolId }.also { check(it >= 0) }
        val rooms = pools[poolIndex].rooms.toMutableList()
        val removed = rooms.firstOrNull { it.id == roomId } ?: error("Room not found.")
        rooms.removeAll { it.id == roomId }
        pools[poolIndex] = pools[poolIndex].copy(rooms = rooms, latestStatus = "Room ${removed.number} removed")
    }
    override suspend fun assignGuest(poolId: UUID, roomId: UUID, guest: AccommodationGuest, notes: String?) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        mutateRoom(poolId, roomId) { room ->
            require(room.availableBeds > 0) { "This room is already at capacity." }
            require(room.allotments.none { it.guest.email.equals(guest.email, true) }) { "This guest is already assigned." }
            room.copy(allotments = room.allotments + RoomAllotment(guest = guest, notes = notes))
        }
    }
    override suspend fun unassign(poolId: UUID, roomId: UUID, allotmentId: UUID) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        mutateRoom(poolId, roomId) { room ->
            check(room.allotments.any { it.id == allotmentId }) { "Allotment not found." }
            room.copy(allotments = room.allotments.filterNot { it.id == allotmentId })
        }
    }
    private fun mutateRoom(poolId: UUID, roomId: UUID, block: (AccommodationRoom) -> AccommodationRoom) {
        val poolIndex = pools.indexOfFirst { it.id == poolId }.also { check(it >= 0) }
        val rooms = pools[poolIndex].rooms.toMutableList()
        val roomIndex = rooms.indexOfFirst { it.id == roomId }.also { check(it >= 0) }
        rooms[roomIndex] = block(rooms[roomIndex])
        pools[poolIndex] = pools[poolIndex].copy(rooms = rooms, latestStatus = "Room ${rooms[roomIndex].number} updated")
    }
}
