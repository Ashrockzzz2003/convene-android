package com.ashapps.convene.data.model

import java.util.UUID

enum class VenueType { HALL, PR, FOOD, SPONSOR }

fun VenueType.label(): String = when (this) {
    VenueType.PR -> "Design"
    else -> name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}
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
    val orgId: String? = null,
    val isHidden: Boolean = false,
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
    val speakers: List<EventSpeaker> = emptyList(),
)
data class EventSpeaker(
    val id: UUID,
    val name: String,
    val email: String,
    val title: String? = null,
    val transportStatus: String = "NONE",
    val accommodationState: String = "NOT_REQUESTED",
    val poolName: String? = null,
    val roomNumber: String? = null,
)
data class HubEventItem(val event: VenueEvent, val venueName: String)
data class VenueDetail(val venue: Venue, val events: List<VenueEvent>)

/** Create / edit payload. [id] null means create. */
data class VenueDraft(
    val id: UUID? = null,
    val name: String,
    val description: String = "",
    val venueType: VenueType = VenueType.HALL,
    val orgId: String? = null,
    val isHidden: Boolean = false,
)

data class EventDraft(
    val venueId: UUID,
    val name: String,
    val description: String = "",
    val startAt: Long,
    val endAt: Long,
)

data class EventSpeakerDraft(
    val name: String,
    val email: String,
    val title: String = "",
)
