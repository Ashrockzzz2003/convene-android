package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.CabCreateResult
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.CabRequestDraft
import com.ashapps.convene.data.model.CabType
import com.ashapps.convene.data.model.CampusLocation
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.LegChangeRequest
import com.ashapps.convene.data.model.LegSchedule
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.model.TransportLocation
import com.ashapps.convene.data.model.TripLeg
import com.ashapps.convene.data.model.deriveTransportStatus
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface TransportService {
    suspend fun fetchRequests(): List<CabRequest>
    suspend fun fetchRequest(id: UUID): CabRequest
    suspend fun create(draft: CabRequestDraft): CabCreateResult
    /** Assign or re-assign a cab to a SCHEDULED / ALLOTTED leg. */
    suspend fun allot(id: UUID, leg: TransportLeg, cabType: CabType, fleet: TransportFleetAssignment)
    /** ALLOTTED → SCHEDULED; clears the cab on that leg. */
    suspend fun unallot(id: UUID, leg: TransportLeg)
    suspend fun complete(id: UUID, leg: TransportLeg, distanceKm: Double)
    suspend fun cancel(id: UUID, leg: TransportLeg, reason: String)
    /** CANCELLED → SCHEDULED, or back to ALLOTTED keeping the previous cab. */
    suspend fun reopen(id: UUID, leg: TransportLeg, keepCab: Boolean)
    /** Add a missing leg, or move the place/time of one that isn't DONE. */
    suspend fun schedule(id: UUID, leg: TransportLeg, schedule: LegSchedule)

    /** The signed-in user's active request (any leg SCHEDULED/ALLOTTED), or null. */
    suspend fun fetchMine(): CabRequest?
    /** Self-booking; the server allows only one active request per user. Blank email → account email. */
    suspend fun createMine(draft: CabRequestDraft): CabRequest
    /** Add a missing leg to the active request, or move/reopen one that has no driver yet. */
    suspend fun scheduleMine(leg: TransportLeg, schedule: LegSchedule): CabRequest
    /** Cancel a leg that has no driver yet. */
    suspend fun cancelMine(leg: TransportLeg, reason: String): CabRequest
    /**
     * Ask the desk to cancel or reschedule an ALLOTTED leg. Replaces any open request on that leg.
     * Leg stays ALLOTTED until the desk acts.
     */
    suspend fun requestChangeMine(
        leg: TransportLeg,
        intent: ChangeRequestIntent,
        message: String,
        proposed: LegSchedule? = null,
    ): CabRequest
    /** Withdraw an open change-of-plans request on [leg]. */
    suspend fun withdrawChangeMine(leg: TransportLeg): CabRequest
}

@Singleton
class MockTransportService @Inject constructor() : TransportService {
    private val lock = Mutex()
    private val hour = 3_600_000L
    private val requests = mutableListOf(
        CabRequest(
            uuid("C1000001-0000-4000-8000-000000000001"),
            guestName = "Meera S.",
            guestEmail = "meera@example.com",
            notes = "VIP guest — placard at arrivals",
            pickup = TripLeg(LegStatus.SCHEDULED, TransportLocation.AIRPORT, expectedAt = now() + hour),
        ),
        CabRequest(
            uuid("C1000002-0000-4000-8000-000000000002"),
            guestName = "Ravi K.",
            guestEmail = "ravi@example.com",
            pickup = TripLeg(
                LegStatus.ALLOTTED,
                TransportLocation.RAILWAY_STATION,
                expectedAt = now() + 2 * hour,
                cabType = CabType.COLLEGE,
                fleet = TransportFleetAssignment("TN 09 AB 1234", "Kumar", "+91 98765 43210", "Innova"),
            ),
            drop = TripLeg(LegStatus.SCHEDULED, TransportLocation.RAILWAY_STATION, expectedAt = now() + 50 * hour),
        ),
        CabRequest(
            uuid("C1000004-0000-4000-8000-000000000004"),
            guestName = "Prof. Iyer",
            guestEmail = "iyer@example.com",
            pickup = TripLeg(
                LegStatus.DONE,
                TransportLocation.AIRPORT,
                expectedAt = now() - 4 * hour,
                cabType = CabType.PRIVATE,
                fleet = TransportFleetAssignment("TN 22 CD 5678", "Selvam", "+91 90000 11111", "Dzire"),
                distanceKm = 38.0,
            ),
        ),
    ).map { it.copy(status = deriveTransportStatus(it.pickup, it.drop)) }.toMutableList()

    override suspend fun fetchRequests() = lock.withLock {
        DebugMockLatency.maybeDelay(400)
        requests.toList()
    }

    override suspend fun fetchRequest(id: UUID) = lock.withLock { requests.first { it.id == id } }

    override suspend fun create(draft: CabRequestDraft) = lock.withLock {
        require(draft.guestEmail.isNotBlank()) { "Guest email is required." }
        require(draft.pickup != null || draft.drop != null) { "Add a pickup or a drop." }
        val pickup = draft.pickup?.toLeg()
        val drop = draft.drop?.toLeg()
        val request = CabRequest(
            guestName = draft.guestName,
            guestEmail = draft.guestEmail.trim().lowercase(),
            notes = draft.notes.ifBlank { null },
            pickup = pickup,
            drop = drop,
            status = deriveTransportStatus(pickup, drop),
        )
        requests += request
        CabCreateResult(requestId = request.id, provisionalPassword = "mock-temp-pass")
    }

    override suspend fun allot(id: UUID, leg: TransportLeg, cabType: CabType, fleet: TransportFleetAssignment) =
        mutateLeg(id, leg) {
            require(it.status == LegStatus.SCHEDULED || it.status == LegStatus.ALLOTTED) {
                "Can’t assign a cab to a ${it.status.name.lowercase()} trip."
            }
            it.copy(status = LegStatus.ALLOTTED, cabType = cabType, fleet = fleet, changeRequest = null)
        }

    override suspend fun unallot(id: UUID, leg: TransportLeg) = mutateLeg(id, leg) {
        require(it.status == LegStatus.ALLOTTED)
        it.copy(status = LegStatus.SCHEDULED, cabType = null, fleet = null, changeRequest = null)
    }

    override suspend fun complete(id: UUID, leg: TransportLeg, distanceKm: Double) = mutateLeg(id, leg) {
        require(it.status == LegStatus.ALLOTTED)
        require(distanceKm > 0) { "Distance must be more than 0 km." }
        it.copy(status = LegStatus.DONE, distanceKm = distanceKm, changeRequest = null)
    }

    override suspend fun cancel(id: UUID, leg: TransportLeg, reason: String) = mutateLeg(id, leg) {
        require(it.status == LegStatus.SCHEDULED || it.status == LegStatus.ALLOTTED)
        require(reason.isNotBlank()) { "A cancellation reason is required." }
        it.copy(status = LegStatus.CANCELLED, cancellationReason = reason, changeRequest = null)
    }

    override suspend fun reopen(id: UUID, leg: TransportLeg, keepCab: Boolean) = mutateLeg(id, leg) {
        require(it.status == LegStatus.CANCELLED)
        if (keepCab) {
            require(it.fleet != null) { "No cab to restore — assign one instead." }
            it.copy(status = LegStatus.ALLOTTED, cancellationReason = null)
        } else {
            it.copy(status = LegStatus.SCHEDULED, cancellationReason = null, cabType = null, fleet = null)
        }
    }

    override suspend fun schedule(id: UUID, leg: TransportLeg, schedule: LegSchedule) = lock.withLock {
        update(id) { request ->
            val current = request.leg(leg)
            require(current?.status != LegStatus.DONE) { "Can’t reschedule a completed trip." }
            val next = current?.copy(
                status = if (current.status == LegStatus.CANCELLED) LegStatus.SCHEDULED else current.status,
                location = schedule.location,
                mapsUrl = schedule.mapsUrl,
                expectedAt = schedule.expectedAt,
                campusLocation = schedule.campusLocation ?: current.campusLocation,
                cancellationReason = if (current.status == LegStatus.CANCELLED) null else current.cancellationReason,
                changeRequest = null,
            ) ?: schedule.toLeg()
            request.withLeg(leg, next)
        }
    }

    private var mineId: UUID? = null

    override suspend fun fetchMine() = lock.withLock {
        DebugMockLatency.maybeDelay(400)
        requests.firstOrNull { it.id == mineId && it.isActive() }
    }

    override suspend fun createMine(draft: CabRequestDraft) = lock.withLock {
        require(draft.pickup != null || draft.drop != null) { "Add a pickup or a drop." }
        require(requests.none { it.id == mineId && it.isActive() }) { "You already have an active cab request." }
        val pickup = draft.pickup?.toLeg(guest = true)
        val drop = draft.drop?.toLeg(guest = true)
        val created = CabRequest(
            guestName = draft.guestName.trim(),
            guestEmail = draft.guestEmail.trim().lowercase().ifBlank { "guest@example.com" },
            notes = draft.notes.trim().ifBlank { null },
            pickup = pickup,
            drop = drop,
            status = deriveTransportStatus(pickup, drop),
        )
        requests += created
        mineId = created.id
        created
    }

    override suspend fun scheduleMine(leg: TransportLeg, schedule: LegSchedule) = mutateMine(leg) { current ->
        current?.copy(
            status = LegStatus.SCHEDULED,
            location = schedule.location,
            mapsUrl = schedule.mapsUrl,
            expectedAt = schedule.expectedAt,
            campusLocation = CampusLocation.COLLEGE,
            cancellationReason = null,
        ) ?: schedule.toLeg(guest = true)
    }

    override suspend fun cancelMine(leg: TransportLeg, reason: String) = mutateMine(leg) { current ->
        require(current?.status == LegStatus.SCHEDULED) {
            "Only an unassigned (SCHEDULED) leg can be cancelled by the guest."
        }
        require(reason.isNotBlank()) { "A cancellation reason is required." }
        current.copy(status = LegStatus.CANCELLED, cancellationReason = reason.trim())
    }

    override suspend fun requestChangeMine(
        leg: TransportLeg,
        intent: ChangeRequestIntent,
        message: String,
        proposed: LegSchedule?,
    ) = lock.withLock {
        val mine = requireNotNull(requests.firstOrNull { it.id == mineId && it.isActive() }) {
            "No active cab request."
        }
        val current = requireNotNull(mine.leg(leg)) { "This request has no ${leg.apiName}." }
        require(current.status == LegStatus.ALLOTTED) {
            "Change requests are only for trips that already have a driver."
        }
        require(message.isNotBlank()) { "Add a short note for the desk." }
        val schedule = when (intent) {
            ChangeRequestIntent.CANCEL -> null
            ChangeRequestIntent.RESCHEDULE -> {
                require(proposed != null) { "Pick a new time and place." }
                proposed
            }
        }
        update(mine.id) {
            it.withLeg(
                leg,
                current.copy(
                    changeRequest = LegChangeRequest(
                        intent = intent,
                        message = message.trim(),
                        proposedSchedule = schedule,
                        requestedAt = now(),
                    ),
                ),
            )
        }
        requests.first { it.id == mine.id }
    }

    override suspend fun withdrawChangeMine(leg: TransportLeg) = lock.withLock {
        val mine = requireNotNull(requests.firstOrNull { it.id == mineId && it.isActive() }) {
            "No active cab request."
        }
        val current = requireNotNull(mine.leg(leg)) { "This request has no ${leg.apiName}." }
        require(current.changeRequest != null) { "Nothing to withdraw." }
        update(mine.id) { it.withLeg(leg, current.copy(changeRequest = null)) }
        requests.first { it.id == mine.id }
    }

    private suspend fun mutateMine(leg: TransportLeg, block: (TripLeg?) -> TripLeg) = lock.withLock {
        val mine = requireNotNull(requests.firstOrNull { it.id == mineId && it.isActive() }) {
            "No active cab request."
        }
        val current = mine.leg(leg)
        require(current?.status != LegStatus.ALLOTTED && current?.status != LegStatus.DONE) {
            "This leg already has a driver or is complete — ask the transport desk."
        }
        update(mine.id) { it.withLeg(leg, block(current)) }
        requests.first { it.id == mine.id }
    }

    private fun CabRequest.isActive() = listOfNotNull(pickup, drop).any {
        it.status == LegStatus.SCHEDULED || it.status == LegStatus.ALLOTTED
    }

    private suspend fun mutateLeg(id: UUID, leg: TransportLeg, block: (TripLeg) -> TripLeg) = lock.withLock {
        update(id) { request ->
            val current = requireNotNull(request.leg(leg)) { "This request has no ${leg.apiName}." }
            request.withLeg(leg, block(current))
        }
    }

    private fun update(id: UUID, block: (CabRequest) -> CabRequest) {
        val index = requests.indexOfFirst { it.id == id }
        check(index >= 0)
        val next = block(requests[index])
        requests[index] = next.copy(status = deriveTransportStatus(next.pickup, next.drop))
    }

    private fun CabRequest.withLeg(leg: TransportLeg, value: TripLeg) = when (leg) {
        TransportLeg.PICKUP -> copy(pickup = value)
        TransportLeg.DROP -> copy(drop = value)
    }

    private fun LegSchedule.toLeg(guest: Boolean = false) = TripLeg(
        status = LegStatus.SCHEDULED,
        location = location,
        mapsUrl = mapsUrl,
        expectedAt = expectedAt,
        campusLocation = if (guest) CampusLocation.COLLEGE else (campusLocation ?: CampusLocation.COLLEGE),
    )

    private fun now() = System.currentTimeMillis()
}
