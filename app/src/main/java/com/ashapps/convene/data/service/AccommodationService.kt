package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.AccommodationAllotResult
import com.ashapps.convene.data.model.AccommodationGuest
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.AccommodationPoolDraft
import com.ashapps.convene.data.model.AccommodationPoolStatus
import com.ashapps.convene.data.model.AccommodationRoom
import com.ashapps.convene.data.model.AccommodationRoomDraft
import com.ashapps.convene.data.model.AccommodationRoomType
import com.ashapps.convene.data.model.BedAllotDraft
import com.ashapps.convene.data.model.RoomAllotment
import com.ashapps.convene.data.model.SelfAccommodationState
import com.ashapps.convene.data.model.SelfAccommodationStatus
import com.ashapps.convene.data.model.StayRequestDraft
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface AccommodationService {
    suspend fun fetchPools(): List<AccommodationPool>
    suspend fun fetchPool(id: UUID): AccommodationPool
    suspend fun fetchMyStatus(): SelfAccommodationStatus
    suspend fun requestStay(draft: StayRequestDraft)
    suspend fun createPool(draft: AccommodationPoolDraft): AccommodationPool
    suspend fun updatePool(id: UUID, draft: AccommodationPoolDraft): AccommodationPool
    suspend fun deletePool(id: UUID)
    suspend fun moveRoom(poolId: UUID, roomId: UUID, destinationPoolId: UUID): AccommodationRoom
    suspend fun createRoom(poolId: UUID, draft: AccommodationRoomDraft): AccommodationRoom
    suspend fun updateRoom(poolId: UUID, roomId: UUID, draft: AccommodationRoomDraft): AccommodationRoom
    suspend fun deleteRoom(poolId: UUID, roomId: UUID)
    suspend fun assignGuest(poolId: UUID, roomId: UUID, draft: BedAllotDraft): AccommodationAllotResult
    suspend fun unassign(poolId: UUID, roomId: UUID, allotmentId: UUID)
}

@Singleton
class MockAccommodationService @Inject constructor() : AccommodationService {
    private val lock = Mutex()
    private val guest = AccommodationGuest(
        uuid("AC300001-0000-4000-8000-000000000001"),
        "Ananya Rao",
        "ananya@example.com",
        "+91 98765 10001",
    )
    private val pools = mutableListOf(
        AccommodationPool(
            uuid("AC100001-0000-4000-8000-000000000001"),
            "North Residency",
            "North campus · Gate 2",
            AccommodationPoolStatus.FILLING_FAST,
            "Two twin beds remain available",
            listOf(
                AccommodationRoom(
                    uuid("AC200001-0000-4000-8000-000000000001"),
                    "N-101",
                    "Ground floor",
                    AccommodationRoomType.TWIN,
                    2,
                    "Near reception",
                    allotments = listOf(RoomAllotment(guest = guest)),
                ),
                AccommodationRoom(
                    uuid("AC200002-0000-4000-8000-000000000002"),
                    "N-102",
                    "Ground floor",
                    AccommodationRoomType.TWIN,
                    2,
                ),
            ),
        ),
        AccommodationPool(
            uuid("AC100002-0000-4000-8000-000000000002"),
            "Garden Guest House",
            "East garden · Block C",
            AccommodationPoolStatus.READY,
            "All rooms inspected and ready",
            listOf(
                AccommodationRoom(
                    uuid("AC200003-0000-4000-8000-000000000003"),
                    "G-201",
                    "First floor",
                    AccommodationRoomType.SUITE,
                    2,
                ),
            ),
        ),
    )
    private var myStatus = SelfAccommodationStatus(SelfAccommodationState.ALLOTTED, "North Residency", "N-101")

    override suspend fun fetchPools() = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        pools.toList()
    }

    override suspend fun fetchPool(id: UUID) = fetchPools().first { it.id == id }

    override suspend fun fetchMyStatus() = lock.withLock {
        DebugMockLatency.maybeDelay(120)
        myStatus
    }

    override suspend fun requestStay(draft: StayRequestDraft) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        myStatus = SelfAccommodationStatus(
            state = SelfAccommodationState.REQUESTED,
            checkInAt = draft.checkInAt,
            checkOutAt = draft.checkOutAt,
        )
    }

    override suspend fun createPool(draft: AccommodationPoolDraft): AccommodationPool = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val pool = AccommodationPool(
            id = UUID.randomUUID(),
            name = draft.name.trim(),
            location = draft.location.trim(),
            status = AccommodationPoolStatus.READY,
            latestStatus = "New pool",
            rooms = emptyList(),
        )
        pools += pool
        pool
    }

    override suspend fun updatePool(id: UUID, draft: AccommodationPoolDraft): AccommodationPool = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val index = pools.indexOfFirst { it.id == id }.also { check(it >= 0) { "Pool not found." } }
        val updated = pools[index].copy(
            name = draft.name.trim(),
            location = draft.location.trim(),
            latestStatus = "Pool updated",
        )
        pools[index] = updated
        updated
    }

    override suspend fun deletePool(id: UUID) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        check(pools.removeAll { it.id == id }) { "Pool not found." }
    }

    override suspend fun moveRoom(
        poolId: UUID,
        roomId: UUID,
        destinationPoolId: UUID,
    ): AccommodationRoom = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val fromIndex = pools.indexOfFirst { it.id == poolId }.also { check(it >= 0) }
        val toIndex = pools.indexOfFirst { it.id == destinationPoolId }.also { check(it >= 0) }
        val rooms = pools[fromIndex].rooms.toMutableList()
        val room = rooms.firstOrNull { it.id == roomId } ?: error("Room not found.")
        rooms.removeAll { it.id == roomId }
        pools[fromIndex] = pools[fromIndex].copy(rooms = rooms, latestStatus = "Room ${room.number} moved")
        pools[toIndex] = pools[toIndex].copy(
            rooms = pools[toIndex].rooms + room,
            latestStatus = "Room ${room.number} arrived",
        )
        room
    }

    override suspend fun createRoom(poolId: UUID, draft: AccommodationRoomDraft): AccommodationRoom =
        lock.withLock {
            DebugMockLatency.maybeDelay(180)
            val room = AccommodationRoom(
                id = UUID.randomUUID(),
                number = draft.number.trim(),
                floor = draft.floor.trim(),
                type = draft.type,
                capacity = draft.capacity.coerceAtLeast(1),
                notes = draft.notes.trim(),
            )
            val poolIndex = pools.indexOfFirst { it.id == poolId }.also { check(it >= 0) }
            val rooms = pools[poolIndex].rooms + room
            pools[poolIndex] = pools[poolIndex].copy(rooms = rooms, latestStatus = "Room ${room.number} saved")
            room
        }

    override suspend fun updateRoom(
        poolId: UUID,
        roomId: UUID,
        draft: AccommodationRoomDraft,
    ): AccommodationRoom = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        lateinit var updated: AccommodationRoom
        mutateRoom(poolId, roomId) { room ->
            updated = room.copy(
                number = draft.number.trim(),
                floor = draft.floor.trim(),
                type = draft.type,
                capacity = draft.capacity.coerceAtLeast(1),
                notes = draft.notes.trim(),
            )
            updated
        }
        updated
    }

    override suspend fun deleteRoom(poolId: UUID, roomId: UUID) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val poolIndex = pools.indexOfFirst { it.id == poolId }.also { check(it >= 0) }
        val rooms = pools[poolIndex].rooms.toMutableList()
        val removed = rooms.firstOrNull { it.id == roomId } ?: error("Room not found.")
        rooms.removeAll { it.id == roomId }
        pools[poolIndex] = pools[poolIndex].copy(rooms = rooms, latestStatus = "Room ${removed.number} removed")
    }

    override suspend fun assignGuest(
        poolId: UUID,
        roomId: UUID,
        draft: BedAllotDraft,
    ): AccommodationAllotResult = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        require(draft.checkOutAt > draft.checkInAt) { "Check-out must be after check-in." }
        mutateRoom(poolId, roomId) { room ->
            require(room.availableBeds > 0) { "This room is already at capacity." }
            require(room.allotments.none { it.guest.email.equals(draft.guestEmail, true) }) {
                "This guest is already assigned."
            }
            room.copy(
                allotments = room.allotments + RoomAllotment(
                    guest = AccommodationGuest(
                        name = draft.guestName.trim(),
                        email = draft.guestEmail.trim().lowercase(),
                    ),
                    notes = draft.notes,
                    checkInAt = draft.checkInAt,
                    checkOutAt = draft.checkOutAt,
                ),
            )
        }
        AccommodationAllotResult(provisionalPassword = "mock-stay-pass")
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
        pools[poolIndex] = pools[poolIndex].copy(
            rooms = rooms,
            latestStatus = "Room ${rooms[roomIndex].number} updated",
        )
    }
}
