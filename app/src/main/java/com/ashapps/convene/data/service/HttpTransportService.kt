package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.CabCreateResult
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.CabRequestDraft
import com.ashapps.convene.data.model.CabType
import com.ashapps.convene.data.model.CampusLocation
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.LegSchedule
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.model.TransportLeg
import com.ashapps.convene.data.model.TransportLocation
import com.ashapps.convene.data.remote.AllotTransportRequest
import com.ashapps.convene.data.remote.CreateChangeRequestBody
import com.ashapps.convene.data.remote.CreateTransportRequest
import com.ashapps.convene.data.remote.PatchTransportRequest
import com.ashapps.convene.data.remote.ScheduleTransportLeg
import com.ashapps.convene.data.remote.TransportApi
import com.ashapps.convene.data.remote.toApiInstant
import com.ashapps.convene.data.remote.toCabRequest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpTransportService @Inject constructor(
    private val transportApi: TransportApi,
    private val api: ApiHandler,
) : TransportService {

    override suspend fun fetchRequests(): List<CabRequest> = api.runCatching {
        api.unwrap(transportApi.list()).requests.map { it.toCabRequest() }
    }

    override suspend fun fetchRequest(id: UUID): CabRequest = api.runCatching {
        api.unwrap(transportApi.get(id.toString())).toCabRequest()
    }

    override suspend fun create(draft: CabRequestDraft): CabCreateResult = api.runCatching {
        val created = api.unwrap(transportApi.createDesk(draft.toCreateBody()))
        CabCreateResult(
            requestId = UUID.fromString(created.id),
            provisionalPassword = created.provisionalPassword,
        )
    }

    override suspend fun allot(
        id: UUID,
        leg: TransportLeg,
        cabType: CabType,
        fleet: TransportFleetAssignment,
    ) {
        api.runCatching {
            api.unwrap(
                transportApi.allot(
                    id = id.toString(),
                    body = AllotTransportRequest(
                        leg = leg.apiName,
                        cabType = cabType.name,
                        registrationNumber = fleet.registrationNumber.trim(),
                        driverName = fleet.driverName.trim(),
                        driverContact = fleet.driverContact.trim(),
                        carModel = fleet.carModel.trim(),
                    ),
                ),
            )
            Unit
        }
    }

    override suspend fun unallot(id: UUID, leg: TransportLeg) =
        patch(id, PatchTransportRequest(leg = leg.apiName, status = LegStatus.SCHEDULED.name))

    override suspend fun complete(id: UUID, leg: TransportLeg, distanceKm: Double) {
        require(distanceKm > 0) { "Distance must be more than 0 km." }
        patch(
            id,
            PatchTransportRequest(leg = leg.apiName, status = LegStatus.DONE.name, distanceKm = distanceKm),
        )
    }

    override suspend fun cancel(id: UUID, leg: TransportLeg, reason: String) {
        require(reason.isNotBlank()) { "A cancellation reason is required." }
        patch(
            id,
            PatchTransportRequest(
                leg = leg.apiName,
                status = LegStatus.CANCELLED.name,
                cancellationReason = reason.trim(),
            ),
        )
    }

    override suspend fun reopen(id: UUID, leg: TransportLeg, keepCab: Boolean) = patch(
        id,
        PatchTransportRequest(
            leg = leg.apiName,
            status = if (keepCab) LegStatus.ALLOTTED.name else LegStatus.SCHEDULED.name,
        ),
    )

    override suspend fun schedule(id: UUID, leg: TransportLeg, schedule: LegSchedule) =
        patch(id, PatchTransportRequest(leg = leg.apiName, schedule = schedule.toDeskBody()))

    override suspend fun fetchMine(): CabRequest? = api.runCatching {
        api.unwrap(transportApi.getSelf()).request?.toCabRequest()
    }

    override suspend fun createMine(draft: CabRequestDraft): CabRequest {
        require(draft.pickup != null || draft.drop != null) { "Add a pickup or a drop." }
        val body = CreateTransportRequest(
            guestName = draft.guestName.trim(),
            guestEmail = draft.guestEmail.trim().lowercase().ifBlank { null },
            notes = draft.notes.trim().ifBlank { null },
            pickup = draft.pickup?.toGuestBody(),
            drop = draft.drop?.toGuestBody(),
        )
        return api.runCatching { api.unwrap(transportApi.createSelf(body)).toCabRequest() }
    }

    override suspend fun scheduleMine(leg: TransportLeg, schedule: LegSchedule): CabRequest {
        val body = PatchTransportRequest(leg = leg.apiName, schedule = schedule.toGuestBody())
        return api.runCatching { api.unwrap(transportApi.updateSelf(body)).toCabRequest() }
    }

    override suspend fun cancelMine(leg: TransportLeg, reason: String): CabRequest {
        require(reason.isNotBlank()) { "A cancellation reason is required." }
        val body = PatchTransportRequest(
            leg = leg.apiName,
            status = LegStatus.CANCELLED.name,
            cancellationReason = reason.trim(),
        )
        return api.runCatching { api.unwrap(transportApi.updateSelf(body)).toCabRequest() }
    }

    override suspend fun requestChangeMine(
        leg: TransportLeg,
        intent: ChangeRequestIntent,
        message: String,
        proposed: LegSchedule?,
    ): CabRequest {
        require(message.isNotBlank()) { "Add a short note for the desk." }
        if (intent == ChangeRequestIntent.RESCHEDULE) {
            require(proposed != null) { "Pick a new time and place." }
        }
        val body = CreateChangeRequestBody(
            leg = leg.apiName,
            intent = intent.name,
            message = message.trim(),
            proposedSchedule = proposed?.takeIf { intent == ChangeRequestIntent.RESCHEDULE }?.toGuestBody(),
        )
        return api.runCatching { api.unwrap(transportApi.createChangeRequest(body)).toCabRequest() }
    }

    override suspend fun withdrawChangeMine(leg: TransportLeg): CabRequest = api.runCatching {
        api.unwrap(transportApi.deleteChangeRequest(leg.apiName)).toCabRequest()
    }

    private suspend fun patch(id: UUID, body: PatchTransportRequest) {
        api.runCatching {
            api.unwrap(transportApi.update(id = id.toString(), body = body))
            Unit
        }
    }

    private fun CabRequestDraft.toCreateBody(): CreateTransportRequest {
        require(guestEmail.isNotBlank()) { "Guest email is required." }
        require(pickup != null || drop != null) { "Add a pickup or a drop." }
        return CreateTransportRequest(
            guestName = guestName.trim(),
            guestEmail = guestEmail.trim().lowercase(),
            notes = notes.trim().ifBlank { null },
            pickup = pickup?.toDeskBody(),
            drop = drop?.toDeskBody(),
        )
    }

    /** Desk may set campus; default COLLEGE when omitted on the draft. */
    private fun LegSchedule.toDeskBody(): ScheduleTransportLeg = toBody(
        campus = campusLocation ?: CampusLocation.COLLEGE,
    )

    /** Guests must not send campus_location — the API stores COLLEGE. */
    private fun LegSchedule.toGuestBody(): ScheduleTransportLeg = toBody(campus = null)

    private fun LegSchedule.toBody(campus: CampusLocation?): ScheduleTransportLeg {
        require(location != TransportLocation.GOOGLE_MAPS_URL || !mapsUrl.isNullOrBlank()) {
            "A Google Maps link is required for a map location."
        }
        return ScheduleTransportLeg(
            location = location.name,
            expectedAt = expectedAt.toApiInstant(),
            mapsUrl = mapsUrl?.trim()?.takeIf { location == TransportLocation.GOOGLE_MAPS_URL },
            campusLocation = campus?.name,
        )
    }
}
