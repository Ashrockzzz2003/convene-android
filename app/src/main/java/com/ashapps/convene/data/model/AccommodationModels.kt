package com.ashapps.convene.data.model

import java.util.UUID

enum class AccommodationRoomType { SINGLE, TWIN, TRIPLE, DORMITORY, SUITE }
enum class AccommodationRoomGender { MALE, FEMALE }
enum class AccommodationPoolStatus { READY, FILLING_FAST, FULL, ATTENTION }
data class AccommodationGuest(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val email: String,
    val phone: String? = null,
)
data class RoomAllotment(
    val id: UUID = UUID.randomUUID(),
    val guest: AccommodationGuest,
    val allottedAt: Long = System.currentTimeMillis(),
    val notes: String? = null,
    val checkInAt: Long? = null,
    val checkOutAt: Long? = null,
) {
    fun isActive(now: Long = System.currentTimeMillis()): Boolean =
        checkOutAt == null || checkOutAt >= now
}
data class AccommodationRoom(
    val id: UUID,
    val number: String,
    val floor: String,
    val type: AccommodationRoomType,
    val capacity: Int,
    val notes: String = "",
    val gender: AccommodationRoomGender? = null,
    val ac: Boolean? = null,
    val allotments: List<RoomAllotment> = emptyList(),
) {
    val availableBeds get() = (capacity - allotments.size).coerceAtLeast(0)
}
data class AccommodationRoomDraft(
    val number: String,
    val floor: String,
    val type: AccommodationRoomType = AccommodationRoomType.TWIN,
    val capacity: Int = 2,
    val notes: String = "",
    val gender: AccommodationRoomGender? = null,
    val ac: Boolean? = null,
)

data class AccommodationPoolDraft(
    val name: String,
    val location: String,
)
data class AccommodationPool(
    val id: UUID,
    val name: String,
    val location: String,
    val status: AccommodationPoolStatus,
    val latestStatus: String,
    val rooms: List<AccommodationRoom>,
) {
    val capacity get() = rooms.sumOf { it.capacity }
    val allottedCount get() = rooms.sumOf { it.allotments.size }
}
enum class SelfAccommodationState { NOT_REQUESTED, REQUESTED, ALLOTTED }
data class SelfAccommodationStatus(
    val state: SelfAccommodationState,
    val poolName: String? = null,
    val roomNumber: String? = null,
    val allotmentId: UUID? = null,
    val checkInAt: Long? = null,
    val checkOutAt: Long? = null,
)

/** Desk bed allot — API requires check-in/out. */
data class BedAllotDraft(
    val guestName: String,
    val guestEmail: String,
    val notes: String? = null,
    val checkInAt: Long,
    val checkOutAt: Long,
)

data class StayRequestDraft(
    val checkInAt: Long,
    val checkOutAt: Long,
)

data class AccommodationAllotResult(
    val provisionalPassword: String? = null,
)

/** Hosted conference stay window (API rejects dates outside this range). */
val CONFERENCE_STAY_START_MS: Long = java.time.Instant.parse("2026-12-01T00:00:00Z").toEpochMilli()
val CONFERENCE_STAY_END_MS: Long = java.time.Instant.parse("2026-12-08T00:00:00Z").toEpochMilli()

fun defaultStayWindow(
    checkInOffsetMs: Long = 86_400_000L,
    nights: Int = 3,
): Pair<Long, Long> {
    val nightMs = 86_400_000L
    val proposedIn = System.currentTimeMillis() + checkInOffsetMs
    val latestIn = CONFERENCE_STAY_END_MS - nights * nightMs
    val checkIn = proposedIn.coerceIn(CONFERENCE_STAY_START_MS, latestIn.coerceAtLeast(CONFERENCE_STAY_START_MS))
    val checkOut = (checkIn + nights * nightMs).coerceAtMost(CONFERENCE_STAY_END_MS)
    return checkIn to checkOut
}

fun conferenceStayPresets(): List<Pair<String, Pair<Long, Long>>> = listOf(
    "1–4 Dec" to (CONFERENCE_STAY_START_MS to CONFERENCE_STAY_START_MS + 3 * 86_400_000L),
    "1–8 Dec" to (CONFERENCE_STAY_START_MS to CONFERENCE_STAY_END_MS),
)
