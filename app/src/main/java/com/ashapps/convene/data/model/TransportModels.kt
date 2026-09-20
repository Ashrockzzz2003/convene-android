package com.ashapps.convene.data.model

import java.util.UUID

enum class TransportRequestStatus { NEW, ALLOTTED, DONE, CANCELLED }
enum class PickupLocation { AIRPORT, RAILWAY_STATION, GOOGLE_MAPS_URL }
data class TransportFleetAssignment(
    val registrationNumber: String,
    val driverName: String,
    val driverContact: String,
    val carModel: String,
)
data class CabTask(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val notes: String? = null,
    val pickupLocation: PickupLocation,
    val expectedAt: Long,
    val status: TransportRequestStatus = TransportRequestStatus.NEW,
    val fleet: TransportFleetAssignment? = null,
    val cancellationReason: String? = null,
)
data class CabRequestDraft(
    val guestName: String,
    val pickupLocation: PickupLocation,
    val expectedAt: Long,
    val notes: String = "",
)
