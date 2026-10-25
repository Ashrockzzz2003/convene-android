package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.AccommodationAllotResult
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.AccommodationPoolDraft
import com.ashapps.convene.data.model.AccommodationRoom
import com.ashapps.convene.data.model.AccommodationRoomDraft
import com.ashapps.convene.data.model.BedAllotDraft
import com.ashapps.convene.data.model.SelfAccommodationStatus
import com.ashapps.convene.data.model.StayRequestDraft
import com.ashapps.convene.data.remote.AccommodationApi
import com.ashapps.convene.data.remote.CreateAccommodationPoolRequest
import com.ashapps.convene.data.remote.CreateAccommodationRoomRequest
import com.ashapps.convene.data.remote.MoveAccommodationRoomRequest
import com.ashapps.convene.data.remote.CreateBedAllotmentRequest
import com.ashapps.convene.data.remote.CreateStayRequestBody
import com.ashapps.convene.data.remote.PatchAccommodationPoolRequest
import com.ashapps.convene.data.remote.PatchAccommodationRoomRequest
import com.ashapps.convene.data.remote.toAccommodationPool
import com.ashapps.convene.data.remote.toAccommodationRoom
import com.ashapps.convene.data.remote.toApiInstant
import com.ashapps.convene.data.remote.toSelfAccommodationStatus
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpAccommodationService @Inject constructor(
    private val accommodationApi: AccommodationApi,
    private val api: ApiHandler,
) : AccommodationService {

    override suspend fun fetchPools(): List<AccommodationPool> = api.runCatching {
        api.unwrap(accommodationApi.listPools()).pools.map { it.toAccommodationPool() }
    }

    override suspend fun fetchPool(id: UUID): AccommodationPool = api.runCatching {
        api.unwrap(accommodationApi.getPool(id.toString())).toAccommodationPool()
    }

    override suspend fun fetchMyStatus(): SelfAccommodationStatus = api.runCatching {
        api.unwrap(accommodationApi.me()).toSelfAccommodationStatus()
    }

    override suspend fun createPool(draft: AccommodationPoolDraft): AccommodationPool = api.runCatching {
        api.unwrap(
            accommodationApi.createPool(
                CreateAccommodationPoolRequest(
                    name = draft.name.trim(),
                    location = draft.location.trim(),
                ),
            ),
        ).toAccommodationPool()
    }

    override suspend fun updatePool(id: UUID, draft: AccommodationPoolDraft): AccommodationPool =
        api.runCatching {
            api.unwrap(
                accommodationApi.updatePool(
                    id.toString(),
                    PatchAccommodationPoolRequest(
                        name = draft.name.trim(),
                        location = draft.location.trim(),
                    ),
                ),
            ).toAccommodationPool()
        }

    override suspend fun deletePool(id: UUID) {
        api.runCatching {
            api.unwrap(accommodationApi.deletePool(id.toString()))
            Unit
        }
    }

    override suspend fun moveRoom(
        poolId: UUID,
        roomId: UUID,
        destinationPoolId: UUID,
    ): AccommodationRoom = api.runCatching {
        api.unwrap(
            accommodationApi.moveRoom(
                poolId = poolId.toString(),
                roomId = roomId.toString(),
                body = MoveAccommodationRoomRequest(poolId = destinationPoolId.toString()),
            ),
        ).toAccommodationRoom()
    }

    override suspend fun requestStay(draft: StayRequestDraft) {
        api.runCatching {
            api.unwrap(
                accommodationApi.requestStay(
                    CreateStayRequestBody(
                        checkInAt = draft.checkInAt.toApiInstant(),
                        checkOutAt = draft.checkOutAt.toApiInstant(),
                    ),
                ),
            )
            Unit
        }
    }

    override suspend fun createRoom(
        poolId: UUID,
        draft: AccommodationRoomDraft,
    ): AccommodationRoom = api.runCatching {
        api.unwrap(
            accommodationApi.createRoom(
                poolId = poolId.toString(),
                body = CreateAccommodationRoomRequest(
                    number = draft.number.trim(),
                    floor = draft.floor.trim(),
                    roomType = draft.type.name,
                    capacity = draft.capacity.coerceAtLeast(1),
                    notes = draft.notes.trim().ifBlank { null },
                    gender = draft.gender?.name,
                    ac = draft.ac,
                ),
            ),
        ).toAccommodationRoom()
    }

    override suspend fun updateRoom(
        poolId: UUID,
        roomId: UUID,
        draft: AccommodationRoomDraft,
    ): AccommodationRoom = api.runCatching {
        api.unwrap(
            accommodationApi.updateRoom(
                poolId = poolId.toString(),
                roomId = roomId.toString(),
                body = PatchAccommodationRoomRequest(
                    number = draft.number.trim(),
                    floor = draft.floor.trim(),
                    roomType = draft.type.name,
                    capacity = draft.capacity.coerceAtLeast(1),
                    notes = draft.notes.trim(),
                    gender = draft.gender?.name,
                    ac = draft.ac,
                ),
            ),
        ).toAccommodationRoom()
    }

    override suspend fun deleteRoom(poolId: UUID, roomId: UUID) {
        api.runCatching {
            api.unwrap(
                accommodationApi.deleteRoom(
                    poolId = poolId.toString(),
                    roomId = roomId.toString(),
                ),
            )
            Unit
        }
    }

    override suspend fun assignGuest(
        poolId: UUID,
        roomId: UUID,
        draft: BedAllotDraft,
    ): AccommodationAllotResult = api.runCatching {
        require(draft.checkOutAt > draft.checkInAt) { "Check-out must be after check-in." }
        val created = api.unwrap(
            accommodationApi.allotBed(
                poolId = poolId.toString(),
                roomId = roomId.toString(),
                body = CreateBedAllotmentRequest(
                    guestName = draft.guestName.trim(),
                    guestEmail = draft.guestEmail.trim().lowercase(),
                    notes = draft.notes?.trim()?.ifBlank { null },
                    checkInAt = draft.checkInAt.toApiInstant(),
                    checkOutAt = draft.checkOutAt.toApiInstant(),
                ),
            ),
        )
        AccommodationAllotResult(provisionalPassword = created.provisionalPassword)
    }

    override suspend fun unassign(poolId: UUID, roomId: UUID, allotmentId: UUID) {
        api.runCatching {
            api.unwrap(
                accommodationApi.deleteAllotment(
                    poolId = poolId.toString(),
                    roomId = roomId.toString(),
                    allotId = allotmentId.toString(),
                ),
            )
            Unit
        }
    }
}
