package com.ashapps.convene.data.model

import java.util.UUID

enum class StatusTargetType {
    VENUE, EVENT, TRANSPORT, PROCUREMENT, BILL, POSTER,
    ACCOMMODATION_POOL, ACCOMMODATION_ROOM, STAFF_ASSIGNMENT,
}

data class StatusTarget(val type: StatusTargetType, val id: UUID)
enum class StatusCategory { INFO, WARNING, BLOCKED, COMPLETED }
enum class StatusSource { MANUAL, AI_GENERATED }
data class StatusUpdateEntry(
    val id: UUID = UUID.randomUUID(),
    val target: StatusTarget,
    val message: String,
    val category: StatusCategory = StatusCategory.INFO,
    val source: StatusSource = StatusSource.MANUAL,
    val authorName: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
)

enum class StaffCategory { COLLEGE_STAFF, STUDENT, OTHER }
enum class Vertical { HALL, PR, FOOD, SPONSOR, TRANSPORT, ACCOMMODATION, FINANCE }
enum class WorkStatus { UPCOMING, ONGOING, AT_RISK, COMPLETED }
data class StaffMember(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val email: String,
    val phone: String? = null,
    val category: StaffCategory,
    val verticals: Set<Vertical> = emptySet(),
)
data class StaffAssignment(
    val id: UUID = UUID.randomUUID(),
    val staffId: UUID,
    val target: StatusTarget,
    val role: String,
    val status: WorkStatus = WorkStatus.UPCOMING,
)

data class NotificationScope(val type: StatusTargetType, val id: UUID)
data class NotificationDraft(
    val subject: String,
    val message: String,
    val to: String = "Involved staff",
    val cc: String = "",
)
data class SentNotificationRecord(
    val id: UUID = UUID.randomUUID(),
    val scope: NotificationScope,
    val subject: String,
    val message: String,
    val to: String,
    val cc: String,
    val senderName: String,
    val sentAt: Long = System.currentTimeMillis(),
)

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
enum class EntryKind { REGISTERED, AD_HOC }
data class EventEntry(
    val id: UUID = UUID.randomUUID(),
    val eventId: UUID,
    val kind: EntryKind,
    val attendeeName: String,
    val email: String? = null,
    val organization: String? = null,
    val gateNote: String? = null,
    val enteredBy: String,
    val enteredAt: Long = System.currentTimeMillis(),
)
data class EventEntryDraft(
    val attendeeName: String,
    val email: String = "",
    val organization: String = "",
    val gateNote: String = "",
)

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

enum class AccommodationRoomType { SINGLE, TWIN, TRIPLE, DORMITORY, SUITE }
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
)
data class AccommodationRoom(
    val id: UUID,
    val number: String,
    val floor: String,
    val type: AccommodationRoomType,
    val capacity: Int,
    val notes: String = "",
    val allotments: List<RoomAllotment> = emptyList(),
) {
    val availableBeds get() = (capacity - allotments.size).coerceAtLeast(0)
}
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
)

@JvmInline value class Money(val paise: Long) {
    fun formatted(): String = "₹%,.2f".format(paise / 100.0)
}
enum class FinanceWorkflowStatus { DRAFT, PENDING_APPROVAL, APPROVED, REJECTED, CANCELLED }
enum class BillStatus { DRAFT, SUBMITTED, PAID, CANCELLED }
data class FinanceProcurement(
    val id: UUID,
    val title: String,
    val purpose: String,
    val category: String,
    val venueName: String,
    val requestedBy: String,
    val vendorName: String,
    val amount: Money,
    val status: FinanceWorkflowStatus,
)
data class FinanceBill(
    val id: UUID = UUID.randomUUID(),
    val procurementId: UUID? = null,
    val billNumber: String,
    val vendorName: String,
    val amount: Money,
    val status: BillStatus,
    val notes: String = "",
)
data class BillDraft(
    val procurementId: UUID? = null,
    val billNumber: String,
    val vendorName: String,
    val amount: Money,
    val status: BillStatus = BillStatus.DRAFT,
    val notes: String = "",
)

enum class PosterType { BANNER, FLEX, SOCIAL, SIGNAGE }
enum class PosterStatus { DRAFT, IN_REVIEW, APPROVED, REJECTED, CANCELLED }
data class Poster(
    val id: UUID,
    val title: String,
    val details: String,
    val posterType: PosterType,
    val status: PosterStatus,
    val venueName: String,
    val requestedBy: String,
    val assignedDesigner: String? = null,
    val rejectionReason: String? = null,
)
data class PosterDraft(
    val title: String,
    val details: String,
    val posterType: PosterType,
    val venueName: String,
    val assignedDesigner: String? = null,
)
