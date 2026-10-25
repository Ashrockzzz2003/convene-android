package com.ashapps.convene.data.model

import java.util.UUID

/** A request carries up to two independent trips: into the venue (pickup) and back out (drop). */
enum class TransportLeg(val apiName: String) {
    PICKUP("pickup"),
    DROP("drop"),
}

/** Per-leg lifecycle: SCHEDULED ⇄ ALLOTTED → DONE; either open state ⇄ CANCELLED. DONE is terminal. */
enum class LegStatus { SCHEDULED, ALLOTTED, DONE, CANCELLED }

/** Request-level status derived by the API from its legs. */
enum class TransportDerivedStatus { OPEN, COMPLETED, CANCELLED }

/**
 * Guest / off-campus side of a leg (airport, station, map pin).
 * AB3/AB2 remain for parsing older rows that stored campus spots in [location].
 */
enum class TransportLocation {
    AIRPORT,
    RAILWAY_STATION,
    GOOGLE_MAPS_URL,
    AB3_FRONT_DESK,
    AB2_FRONT_DESK,
    ;

    val isOffCampus: Boolean
        get() = this == AIRPORT || this == RAILWAY_STATION || this == GOOGLE_MAPS_URL
}

/** Campus meeting point for the other end of the leg. Guests always get [COLLEGE]. */
enum class CampusLocation {
    COLLEGE,
    AB3_FRONT_DESK,
    AB2_FRONT_DESK,
}

enum class CabType { COLLEGE, PRIVATE }

/** Guest ask on an ALLOTTED leg; desk PATCH/allot clears it. Leg stays ALLOTTED until then. */
enum class ChangeRequestIntent { CANCEL, RESCHEDULE }

data class TransportFleetAssignment(
    val registrationNumber: String,
    val driverName: String,
    val driverContact: String,
    val carModel: String,
)

data class LegChangeRequest(
    val intent: ChangeRequestIntent,
    val message: String,
    val proposedSchedule: LegSchedule? = null,
    val requestedAt: Long,
)

data class TripLeg(
    val status: LegStatus,
    val location: TransportLocation,
    val mapsUrl: String? = null,
    val expectedAt: Long,
    val campusLocation: CampusLocation = CampusLocation.COLLEGE,
    val cabType: CabType? = null,
    val fleet: TransportFleetAssignment? = null,
    val distanceKm: Double? = null,
    val cancellationReason: String? = null,
    val changeRequest: LegChangeRequest? = null,
)

data class CabRequest(
    val id: UUID = UUID.randomUUID(),
    val guestName: String,
    val guestEmail: String? = null,
    val guestType: StaffCategory? = null,
    val conferenceRole: ConferenceRole? = null,
    val notes: String? = null,
    val orgId: String? = null,
    val status: TransportDerivedStatus = TransportDerivedStatus.OPEN,
    val pickup: TripLeg? = null,
    val drop: TripLeg? = null,
) {
    fun leg(leg: TransportLeg): TripLeg? = when (leg) {
        TransportLeg.PICKUP -> pickup
        TransportLeg.DROP -> drop
    }
}

/**
 * @param campusLocation desk-only; omit (null) on guest self APIs so the server stores COLLEGE.
 */
data class LegSchedule(
    val location: TransportLocation,
    val expectedAt: Long,
    val mapsUrl: String? = null,
    val campusLocation: CampusLocation? = null,
)

data class CabRequestDraft(
    val guestName: String,
    val guestEmail: String,
    val notes: String = "",
    val pickup: LegSchedule? = null,
    val drop: LegSchedule? = null,
)

/** Desk create may provision a user; password is returned once. */
data class CabCreateResult(
    val requestId: UUID,
    val provisionalPassword: String? = null,
)

fun deriveTransportStatus(vararg legs: TripLeg?): TransportDerivedStatus {
    val present = legs.filterNotNull()
    return when {
        present.any { it.status == LegStatus.SCHEDULED || it.status == LegStatus.ALLOTTED } ->
            TransportDerivedStatus.OPEN
        present.isNotEmpty() && present.all { it.status == LegStatus.CANCELLED } ->
            TransportDerivedStatus.CANCELLED
        else -> TransportDerivedStatus.COMPLETED
    }
}
