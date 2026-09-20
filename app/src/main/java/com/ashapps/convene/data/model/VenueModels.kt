package com.ashapps.convene.data.model

import java.util.UUID

enum class VenueType { HALL, PR, FOOD, SPONSOR }
data class VenueStatusUpdate(
    val message: String,
    val category: StatusCategory,
    val createdAt: Long,
)
data class Venue(
    val id: UUID,
    val name: String,
    val description: String,
    val venueType: VenueType,
    val latestStatusUpdate: VenueStatusUpdate,
    val itemCount: Int,
    val financeItemCount: Int,
    val designItemCount: Int,
)
data class VenueEvent(
    val id: UUID,
    val venueId: UUID,
    val name: String,
    val description: String = "",
    val startTime: Long,
    val endTime: Long,
    val speakerCount: Int,
    val statusSummary: String,
)
data class HubEventItem(val event: VenueEvent, val venueName: String)
data class VenueDetail(val venue: Venue, val events: List<VenueEvent>)
