package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.CabCreateResult
import com.ashapps.convene.data.model.CabRequestDraft
import com.ashapps.convene.data.model.CabTask
import com.ashapps.convene.data.model.PickupLocation
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.remote.AllotTransportRequest
import com.ashapps.convene.data.remote.CreateTransportRequest
import com.ashapps.convene.data.remote.PatchTransportRequest
import com.ashapps.convene.data.remote.TransportApi
import com.ashapps.convene.data.remote.toApiInstant
import com.ashapps.convene.data.remote.toCabTask
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpTransportService @Inject constructor(
    private val transportApi: TransportApi,
    private val api: ApiHandler,
) : TransportService {

    override suspend fun fetchTransportTasks(): List<CabTask> = api.runCatching {
        api.unwrap(transportApi.list()).requests.map { it.toCabTask() }
    }

    override suspend fun fetchTransportTask(id: UUID): CabTask = api.runCatching {
        api.unwrap(transportApi.get(id.toString())).toCabTask()
    }

    override suspend fun submitCabRequest(draft: CabRequestDraft): CabCreateResult =
        api.runCatching {
            val created = api.unwrap(transportApi.createDesk(draft.toCreateBody()))
            CabCreateResult(provisionalPassword = created.provisionalPassword)
        }

    override suspend fun createAndAllot(
        draft: CabRequestDraft,
        assignment: TransportFleetAssignment,
    ): CabCreateResult = api.runCatching {
        val created = api.unwrap(transportApi.createDesk(draft.toCreateBody()))
        api.unwrap(
            transportApi.allot(
                id = created.id,
                body = assignment.toAllotBody(),
            ),
        )
        CabCreateResult(provisionalPassword = created.provisionalPassword)
    }

    override suspend fun assignFleet(taskId: UUID, assignment: TransportFleetAssignment) {
        api.runCatching {
            api.unwrap(
                transportApi.allot(
                    id = taskId.toString(),
                    body = assignment.toAllotBody(),
                ),
            )
            Unit
        }
    }

    override suspend fun clearAllotment(taskId: UUID) {
        api.runCatching {
            api.unwrap(
                transportApi.update(
                    id = taskId.toString(),
                    body = PatchTransportRequest(status = "NEW"),
                ),
            )
            Unit
        }
    }

    override suspend fun completeRequest(taskId: UUID) {
        api.runCatching {
            api.unwrap(
                transportApi.update(
                    id = taskId.toString(),
                    body = PatchTransportRequest(status = "DONE"),
                ),
            )
            Unit
        }
    }

    override suspend fun cancelRequest(taskId: UUID, reason: String?) {
        api.runCatching {
            api.unwrap(
                transportApi.update(
                    id = taskId.toString(),
                    body = PatchTransportRequest(
                        status = "CANCELLED",
                        cancellationReason = reason?.takeIf { it.isNotBlank() } ?: "Cancelled",
                    ),
                ),
            )
            Unit
        }
    }

    override suspend fun reopenAsNew(taskId: UUID) {
        api.runCatching {
            api.unwrap(
                transportApi.update(
                    id = taskId.toString(),
                    body = PatchTransportRequest(status = "NEW"),
                ),
            )
            Unit
        }
    }

    override suspend fun reopenAsAllotted(taskId: UUID) {
        api.runCatching {
            api.unwrap(
                transportApi.update(
                    id = taskId.toString(),
                    body = PatchTransportRequest(status = "ALLOTTED"),
                ),
            )
            Unit
        }
    }

    private fun CabRequestDraft.toCreateBody(): CreateTransportRequest {
        require(guestEmail.isNotBlank()) { "Guest email is required." }
        require(pickupLocation != PickupLocation.GOOGLE_MAPS_URL || !pickupMapsUrl.isNullOrBlank()) {
            "Maps URL is required for GOOGLE_MAPS_URL pickup."
        }
        return CreateTransportRequest(
            guestName = guestName.trim(),
            guestEmail = guestEmail.trim().lowercase(),
            notes = notes.trim().ifBlank { null },
            pickupLocation = pickupLocation.name,
            pickupMapsUrl = pickupMapsUrl,
            expectedAt = expectedAt.toApiInstant(),
        )
    }

    private fun TransportFleetAssignment.toAllotBody() = AllotTransportRequest(
        registrationNumber = registrationNumber.trim(),
        driverName = driverName.trim(),
        driverContact = driverContact.trim(),
        carModel = carModel.trim(),
    )
}
