package com.ashapps.convene.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiEnvelope<T>(
    val data: T? = null,
    val error: ApiErrorBody? = null,
)

/**
 * Backend `ErrResponse` — user-facing text lives in [description].message.
 * Flat [message] is kept for older mocks / partial payloads.
 */
@Serializable
data class ApiErrorBody(
    val type: String? = null,
    val code: String? = null,
    @SerialName("dev_err") val devErr: String? = null,
    val description: ApiErrorDescription? = null,
    val message: String? = null,
) {
    val resolvedMessage: String?
        get() = description?.message?.takeIf { it.isNotBlank() }
            ?: message?.takeIf { it.isNotBlank() }
}

@Serializable
data class ApiErrorDescription(
    val type: String? = null,
    val severity: String? = null,
    val title: String? = null,
    val message: String? = null,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class LoginData(
    val user: ApiUserDto,
    val session: ApiSessionDto? = null,
)

@Serializable
data class MeData(
    val user: ApiUserDto,
)

@Serializable
data class ApiUserDto(
    val id: String,
    val email: String,
    @SerialName("is_platform_administrator") val isPlatformAdministrator: Boolean = false,
    @SerialName("is_general_admin") val isGeneralAdmin: Boolean = false,
    val memberships: List<ApiMembershipDto> = emptyList(),
)

@Serializable
data class ApiMembershipDto(
    @SerialName("org_id") val orgId: String,
    @SerialName("org_slug") val orgSlug: String,
    val role: String,
)

@Serializable
data class ApiSessionDto(
    val id: String? = null,
    val identifier: String? = null,
    val audience: String? = null,
    @SerialName("idle_expires_at") val idleExpiresAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable
data class VenueListData(
    val venues: List<ApiVenueDto> = emptyList(),
)

@Serializable
data class ApiVenueDto(
    val id: String,
    @SerialName("org_id") val orgId: String,
    val name: String,
    val description: String? = null,
    val meta: kotlinx.serialization.json.JsonElement? = null,
    @SerialName("is_hidden") val isHidden: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class CreateVenueRequest(
    @SerialName("org_id") val orgId: String,
    val name: String,
    val description: String? = null,
    val meta: kotlinx.serialization.json.JsonElement? = null,
    @SerialName("is_hidden") val isHidden: Boolean = false,
)

@Serializable
data class PatchVenueRequest(
    val name: String? = null,
    val description: String? = null,
    val meta: kotlinx.serialization.json.JsonElement? = null,
    @SerialName("is_hidden") val isHidden: Boolean? = null,
)

@Serializable
data class StaffAllotmentListData(
    val allotments: List<ApiStaffAllotmentDto> = emptyList(),
)

@Serializable
data class ApiStaffAllotmentDto(
    val id: String,
    @SerialName("org_id") val orgId: String,
    @SerialName("org_member_id") val orgMemberId: String,
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: String,
    @SerialName("venue_id") val venueId: String? = null,
    val title: String,
    val description: String? = null,
    val status: String? = null,
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class CreateStaffAllotmentRequest(
    @SerialName("org_id") val orgId: String,
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    @SerialName("venue_id") val venueId: String? = null,
    val description: String? = null,
    val status: String? = null,
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
)

@Serializable
data class PatchStaffAllotmentRequest(
    @SerialName("user_id") val userId: String? = null,
    @SerialName("venue_id") val venueId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val status: String? = null,
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
)

@Serializable
data class DeleteResultData(
    val deleted: Boolean = false,
)

@Serializable
data class StatusUpdateListData(
    val updates: List<ApiStatusUpdateDto> = emptyList(),
)

@Serializable
data class ApiStatusUpdateDto(
    val id: String,
    @SerialName("org_id") val orgId: String,
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: String,
    val title: String? = null,
    val message: String,
    val category: String? = null,
    val severity: String? = null,
    val source: String? = null,
    @SerialName("author_user_id") val authorUserId: String? = null,
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("author_email") val authorEmail: String? = null,
    val meta: kotlinx.serialization.json.JsonElement? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class CreateStatusUpdateRequest(
    @SerialName("org_id") val orgId: String,
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: String,
    val message: String,
    val title: String? = null,
    val category: String? = null,
    val severity: String? = null,
    val meta: kotlinx.serialization.json.JsonElement? = null,
)

@Serializable
data class PatchStatusUpdateRequest(
    val title: String? = null,
    val message: String? = null,
    val category: String? = null,
    val severity: String? = null,
    val meta: kotlinx.serialization.json.JsonElement? = null,
)

@Serializable
data class TransportListData(
    val requests: List<ApiTransportDto> = emptyList(),
)

@Serializable
data class TransportSelfData(
    val request: ApiTransportDto? = null,
)

@Serializable
data class ApiTransportDto(
    val id: String,
    @SerialName("org_id") val orgId: String? = null,
    @SerialName("derived_status") val derivedStatus: String? = null,
    @SerialName("requester_user_id") val requesterUserId: String? = null,
    @SerialName("guest_name") val guestName: String,
    @SerialName("guest_email") val guestEmail: String? = null,
    val type: String? = null,
    @SerialName("conference_role") val conferenceRole: String? = null,
    val notes: String? = null,
    val pickup: ApiTransportLegDto? = null,
    val drop: ApiTransportLegDto? = null,
    @SerialName("staff_allotments") val staffAllotments: List<ApiTransportStaffDto> = emptyList(),
    @SerialName("latest_status") val latestStatus: ApiTransportLatestStatusDto? = null,
    @SerialName("provisional_password") val provisionalPassword: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ApiTransportLegDto(
    val status: String,
    val location: String,
    @SerialName("campus_location") val campusLocation: String? = null,
    @SerialName("maps_url") val mapsUrl: String? = null,
    @SerialName("expected_at") val expectedAt: String? = null,
    @SerialName("cab_type") val cabType: String? = null,
    val fleet: ApiTransportFleetDto? = null,
    @SerialName("distance_km") val distanceKm: Double? = null,
    @SerialName("cancellation_reason") val cancellationReason: String? = null,
    @SerialName("change_request") val changeRequest: ApiTransportChangeRequestDto? = null,
)

@Serializable
data class ApiTransportChangeRequestDto(
    val intent: String,
    val message: String,
    @SerialName("proposed_schedule") val proposedSchedule: ScheduleTransportLeg? = null,
    @SerialName("requested_at") val requestedAt: String? = null,
)

@Serializable
data class CreateChangeRequestBody(
    val leg: String,
    val intent: String,
    val message: String,
    @SerialName("proposed_schedule") val proposedSchedule: ScheduleTransportLeg? = null,
)

@Serializable
data class ApiTransportFleetDto(
    @SerialName("registration_number") val registrationNumber: String,
    @SerialName("driver_name") val driverName: String,
    @SerialName("driver_contact") val driverContact: String,
    @SerialName("car_model") val carModel: String,
)

@Serializable
data class ApiTransportStaffDto(
    val id: String? = null,
    @SerialName("org_member_id") val orgMemberId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val status: String? = null,
)

@Serializable
data class ApiTransportLatestStatusDto(
    val id: String? = null,
    val message: String? = null,
    val severity: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class CreateTransportRequest(
    @SerialName("guest_name") val guestName: String,
    @SerialName("guest_email") val guestEmail: String? = null,
    val notes: String? = null,
    val pickup: ScheduleTransportLeg? = null,
    val drop: ScheduleTransportLeg? = null,
)

@Serializable
data class ScheduleTransportLeg(
    val location: String,
    @SerialName("expected_at") val expectedAt: String,
    @SerialName("maps_url") val mapsUrl: String? = null,
    @SerialName("campus_location") val campusLocation: String? = null,
)

@Serializable
data class AllotTransportRequest(
    val leg: String,
    @SerialName("cab_type") val cabType: String,
    @SerialName("registration_number") val registrationNumber: String,
    @SerialName("driver_name") val driverName: String,
    @SerialName("driver_contact") val driverContact: String,
    @SerialName("car_model") val carModel: String,
)

/** Always targets one [leg]; send only the fields for the change being made. */
@Serializable
data class PatchTransportRequest(
    val leg: String,
    val status: String? = null,
    @SerialName("cancellation_reason") val cancellationReason: String? = null,
    @SerialName("distance_km") val distanceKm: Double? = null,
    val schedule: ScheduleTransportLeg? = null,
)

// --- Accommodation / Stay ---

@Serializable
data class AccommodationPoolListData(
    val pools: List<ApiAccommodationPoolDto> = emptyList(),
)

@Serializable
data class AccommodationRoomListData(
    val rooms: List<ApiAccommodationRoomDto> = emptyList(),
)

@Serializable
data class ApiAccommodationPoolDto(
    val id: String,
    @SerialName("org_id") val orgId: String? = null,
    val name: String,
    val location: String? = null,
    val status: String? = null,
    val capacity: Int? = null,
    @SerialName("allotted_count") val allottedCount: Int? = null,
    val rooms: List<ApiAccommodationRoomDto> = emptyList(),
    @SerialName("staff_allotments") val staffAllotments: List<ApiTransportStaffDto> = emptyList(),
    @SerialName("latest_status") val latestStatus: ApiTransportLatestStatusDto? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ApiAccommodationRoomDto(
    val id: String,
    @SerialName("pool_id") val poolId: String? = null,
    val number: String,
    val floor: String? = null,
    @SerialName("room_type") val roomType: String? = null,
    val capacity: Int = 1,
    val notes: String? = null,
    val gender: String? = null,
    val ac: Boolean? = null,
    @SerialName("available_beds") val availableBeds: Int? = null,
    val allotments: List<ApiBedAllotmentDto> = emptyList(),
    @SerialName("staff_allotments") val staffAllotments: List<ApiTransportStaffDto> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ApiBedAllotmentDto(
    val id: String,
    @SerialName("room_id") val roomId: String? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("guest_name") val guestName: String,
    @SerialName("guest_email") val guestEmail: String,
    @SerialName("guest_phone") val guestPhone: String? = null,
    val notes: String? = null,
    @SerialName("check_in_at") val checkInAt: String? = null,
    @SerialName("check_out_at") val checkOutAt: String? = null,
    @SerialName("allotted_at") val allottedAt: String? = null,
    @SerialName("provisional_password") val provisionalPassword: String? = null,
)

@Serializable
data class ApiSelfAccommodationDto(
    val state: String,
    @SerialName("pool_name") val poolName: String? = null,
    @SerialName("room_number") val roomNumber: String? = null,
    @SerialName("allotment_id") val allotmentId: String? = null,
    @SerialName("check_in_at") val checkInAt: String? = null,
    @SerialName("check_out_at") val checkOutAt: String? = null,
)

@Serializable
data class CreateAccommodationPoolRequest(
    val name: String,
    val location: String,
)

@Serializable
data class PatchAccommodationPoolRequest(
    val name: String? = null,
    val location: String? = null,
)

@Serializable
data class CreateAccommodationRoomRequest(
    val number: String,
    val floor: String,
    @SerialName("room_type") val roomType: String,
    val capacity: Int,
    val notes: String? = null,
    val gender: String? = null,
    val ac: Boolean? = null,
)

@Serializable
data class PatchAccommodationRoomRequest(
    val number: String? = null,
    val floor: String? = null,
    @SerialName("room_type") val roomType: String? = null,
    val capacity: Int? = null,
    val notes: String? = null,
    val gender: String? = null,
    val ac: Boolean? = null,
)

@Serializable
data class MoveAccommodationRoomRequest(
    @SerialName("pool_id") val poolId: String,
)

@Serializable
data class CreateBedAllotmentRequest(
    @SerialName("guest_name") val guestName: String,
    @SerialName("guest_email") val guestEmail: String,
    val notes: String? = null,
    @SerialName("check_in_at") val checkInAt: String,
    @SerialName("check_out_at") val checkOutAt: String,
)

@Serializable
data class CreateStayRequestBody(
    @SerialName("check_in_at") val checkInAt: String,
    @SerialName("check_out_at") val checkOutAt: String,
)

// --- Event ---

@Serializable
data class EventListData(
    val events: List<ApiEventDto> = emptyList(),
)

@Serializable
data class EventSpeakerListData(
    val speakers: List<ApiEventSpeakerDto> = emptyList(),
)

@Serializable
data class EventRegistrationListData(
    val registrations: List<ApiEventRegistrationDto> = emptyList(),
)

@Serializable
data class EventEntryListData(
    val entries: List<ApiEventEntryDto> = emptyList(),
)

@Serializable
data class ApiEventDto(
    val id: String,
    @SerialName("org_id") val orgId: String? = null,
    @SerialName("venue_id") val venueId: String,
    @SerialName("venue_name") val venueName: String? = null,
    val name: String,
    val description: String? = null,
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
    @SerialName("poster_url") val posterUrl: String? = null,
    @SerialName("speaker_count") val speakerCount: Int = 0,
    val speakers: List<ApiEventSpeakerDto> = emptyList(),
    @SerialName("staff_allotments") val staffAllotments: List<ApiTransportStaffDto> = emptyList(),
    @SerialName("latest_status") val latestStatus: ApiTransportLatestStatusDto? = null,
    @SerialName("status_summary") val statusSummary: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ApiEventSpeakerDto(
    val id: String,
    @SerialName("event_id") val eventId: String? = null,
    @SerialName("user_id") val userId: String? = null,
    val name: String,
    val email: String,
    val title: String? = null,
    val transport: ApiSpeakerTransportDto? = null,
    val accommodation: ApiSpeakerAccommodationDto? = null,
)

@Serializable
data class ApiSpeakerTransportDto(
    val status: String? = null,
    @SerialName("request_id") val requestId: String? = null,
)

@Serializable
data class ApiSpeakerAccommodationDto(
    val state: String? = null,
    @SerialName("pool_name") val poolName: String? = null,
    @SerialName("room_number") val roomNumber: String? = null,
    @SerialName("check_in_at") val checkInAt: String? = null,
    @SerialName("check_out_at") val checkOutAt: String? = null,
)

@Serializable
data class ApiEventRegistrationDto(
    val id: String,
    @SerialName("event_id") val eventId: String? = null,
    val name: String,
    val email: String,
    val organization: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class ApiEventEntryDto(
    val id: String,
    @SerialName("event_id") val eventId: String,
    val kind: String,
    @SerialName("registration_id") val registrationId: String? = null,
    @SerialName("attendee_name") val attendeeName: String,
    val email: String? = null,
    val organization: String? = null,
    @SerialName("gate_note") val gateNote: String? = null,
    @SerialName("entered_by") val enteredBy: String? = null,
    @SerialName("entered_at") val enteredAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class CreateEventRequest(
    @SerialName("venue_id") val venueId: String,
    val name: String,
    val description: String? = null,
    @SerialName("start_at") val startAt: String,
    @SerialName("end_at") val endAt: String,
    @SerialName("poster_url") val posterUrl: String? = null,
)

@Serializable
data class PatchEventRequest(
    @SerialName("venue_id") val venueId: String? = null,
    val name: String? = null,
    val description: String? = null,
    @SerialName("start_at") val startAt: String? = null,
    @SerialName("end_at") val endAt: String? = null,
    @SerialName("poster_url") val posterUrl: String? = null,
)

@Serializable
data class CreateSpeakerRequest(
    val name: String,
    val email: String,
    val title: String? = null,
)

@Serializable
data class PatchSpeakerRequest(
    val name: String? = null,
    val email: String? = null,
    val title: String? = null,
)

@Serializable
data class CreateEventRegistrationRequest(
    val name: String,
    val email: String,
    val organization: String? = null,
)

@Serializable
data class CreateEventEntryRequest(
    val kind: String,
    @SerialName("registration_ids") val registrationIds: List<String>? = null,
    @SerialName("attendee_name") val attendeeName: String? = null,
    val email: String? = null,
    val organization: String? = null,
    @SerialName("gate_note") val gateNote: String? = null,
)

@Serializable
data class PatchEventEntryRequest(
    @SerialName("attendee_name") val attendeeName: String? = null,
    val email: String? = null,
    val organization: String? = null,
    @SerialName("gate_note") val gateNote: String? = null,
)

@Serializable
data class StaffUserListData(
    val users: List<ApiStaffUserDto> = emptyList(),
)

@Serializable
data class ApiStaffUserDto(
    val id: String,
    val name: String,
    val email: String,
    val phone: String? = null,
    val type: String? = null,
    val category: String? = null,
    @SerialName("conference_role") val conferenceRole: String? = null,
    val affiliation: String? = null,
    val state: String? = null,
    @SerialName("is_general_admin") val isGeneralAdmin: Boolean = false,
    @SerialName("is_platform_administrator") val isPlatformAdministrator: Boolean = false,
    @SerialName("demo_password") val demoPassword: Boolean = false,
    val orgs: List<ApiStaffOrgDto> = emptyList(),
    @SerialName("provisional_password") val provisionalPassword: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ApiStaffOrgDto(
    @SerialName("org_id") val orgId: String,
    @SerialName("org_slug") val orgSlug: String,
    val role: String? = null,
)

@Serializable
data class CreateStaffUserRequest(
    val name: String,
    val email: String,
    val phone: String? = null,
    val type: String? = null,
    @SerialName("conference_role") val conferenceRole: String? = null,
    val affiliation: String? = null,
    @SerialName("org_ids") val orgIds: List<String>? = null,
    @SerialName("org_role") val orgRole: String? = null,
    @SerialName("is_general_admin") val isGeneralAdmin: Boolean = false,
    @SerialName("demo_password") val demoPassword: Boolean = false,
)

@Serializable
data class PatchStaffUserRequest(
    val name: String? = null,
    val phone: String? = null,
    val type: String? = null,
    @SerialName("conference_role") val conferenceRole: String? = null,
    val affiliation: String? = null,
    @SerialName("add_org_ids") val addOrgIds: List<String>? = null,
    @SerialName("remove_org_ids") val removeOrgIds: List<String>? = null,
)

@Serializable
data class PosterListData(
    val posters: List<ApiPosterDto> = emptyList(),
)

@Serializable
data class PosterVersionsData(
    val versions: List<ApiPosterDto> = emptyList(),
)

@Serializable
data class ApiPosterDto(
    val id: String,
    val version: Int = 1,
    @SerialName("org_id") val orgId: String? = null,
    @SerialName("venue_id") val venueId: String? = null,
    @SerialName("event_id") val eventId: String? = null,
    val title: String = "",
    val details: String? = null,
    @SerialName("poster_type") val posterType: String? = null,
    @SerialName("audience_type") val audienceType: String? = null,
    val status: String? = null,
    @SerialName("venue_name") val venueName: String? = null,
    @SerialName("event_name") val eventName: String? = null,
    @SerialName("requested_by_user_id") val requestedByUserId: String? = null,
    @SerialName("assigned_designer") val assignedDesigner: String? = null,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("due_at") val dueAt: String? = null,
    val attachments: List<ApiPosterAttachmentDto> = emptyList(),
    val comments: List<ApiPosterCommentDto> = emptyList(),
    val timeline: List<ApiPosterTimelineDto> = emptyList(),
    @SerialName("review_summary") val reviewSummary: ApiApprovalReviewSummaryDto? = null,
    val reviewers: List<ApiApprovalReviewerDto> = emptyList(),
    @SerialName("staff_allotments") val staffAllotments: List<ApiTransportStaffDto> = emptyList(),
    @SerialName("latest_status") val latestStatus: ApiTransportLatestStatusDto? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ApiPosterAttachmentDto(
    val id: String,
    val name: String = "",
    val kind: String? = null,
    @SerialName("storage_key") val storageKey: String? = null,
    @SerialName("download_url") val downloadUrl: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("size_bytes") val sizeBytes: Long? = null,
    val dimensions: String? = null,
    @SerialName("uploaded_by") val uploadedBy: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class ApiPosterAttachmentDownloadDto(
    val id: String,
    val name: String = "",
    val kind: String? = null,
    @SerialName("download_url") val downloadUrl: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable
data class ApiPosterCommentDto(
    val id: String,
    @SerialName("author_user_id") val authorUserId: String? = null,
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("author_email") val authorEmail: String? = null,
    val body: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class ApiPosterTimelineDto(
    val id: String,
    val version: Int = 1,
    val kind: String? = null,
    val message: String = "",
    val detail: String? = null,
    @SerialName("actor_user_id") val actorUserId: String? = null,
    @SerialName("actor_name") val actorName: String? = null,
    @SerialName("actor_email") val actorEmail: String? = null,
    @SerialName("occurred_at") val occurredAt: String? = null,
)

@Serializable
data class ApiApprovalReviewerDto(
    @SerialName("user_id") val userId: String? = null,
    val name: String? = null,
    val email: String? = null,
    val kind: String? = null,
    val status: String? = null,
    val reason: String? = null,
    @SerialName("decided_at") val decidedAt: String? = null,
    @SerialName("org_slug") val orgSlug: String? = null,
    @SerialName("role_name") val roleName: String? = null,
    val stage: Int? = null,
)

@Serializable
data class ApiApprovalReviewSummaryDto(
    @SerialName("pr_admin_approval_required") val prAdminApprovalRequired: Boolean? = null,
    @SerialName("pr_admin_approved") val prAdminApproved: Boolean? = null,
    @SerialName("current_stage") val currentStage: Int? = null,
    @SerialName("mandatory_done") val mandatoryDone: Boolean? = null,
    @SerialName("finance_approved") val financeApproved: Boolean? = null,
    @SerialName("vertical_skipped") val verticalSkipped: Boolean? = null,
)

@Serializable
data class CreatePosterRequest(
    val title: String,
    val details: String? = null,
    @SerialName("poster_type") val posterType: String,
    @SerialName("audience_type") val audienceType: String? = null,
    @SerialName("venue_id") val venueId: String? = null,
    @SerialName("event_id") val eventId: String? = null,
    @SerialName("assigned_designer") val assignedDesigner: String? = null,
    @SerialName("due_at") val dueAt: String? = null,
)

@Serializable
data class PatchPosterRequest(
    val title: String? = null,
    val details: String? = null,
    @SerialName("poster_type") val posterType: String? = null,
    @SerialName("audience_type") val audienceType: String? = null,
    @SerialName("assigned_designer") val assignedDesigner: String? = null,
    @SerialName("due_at") val dueAt: String? = null,
)

@Serializable
data class RejectPosterRequest(
    val reason: String,
)

@Serializable
data class PosterCommentRequest(
    val body: String,
)

@Serializable
data class AddPosterReviewersRequest(
    @SerialName("user_ids") val userIds: List<String>,
)

@Serializable
data class PosterCommentListData(
    val comments: List<ApiPosterCommentDto> = emptyList(),
)

@Serializable
data class PosterTimelineListData(
    val timeline: List<ApiPosterTimelineDto> = emptyList(),
)

@Serializable
data class ApiProcurementDto(
    val id: String,
    @SerialName("org_id") val orgId: String? = null,
    @SerialName("vertical_org_id") val verticalOrgId: String? = null,
    val title: String = "",
    val description: String? = null,
    @SerialName("amount_cents") val amountCents: Long? = null,
    val status: String? = null,
    @SerialName("venue_id") val venueId: String? = null,
    @SerialName("event_id") val eventId: String? = null,
    @SerialName("venue_name") val venueName: String? = null,
    @SerialName("event_name") val eventName: String? = null,
    @SerialName("requested_by_user_id") val requestedByUserId: String? = null,
    @SerialName("requested_by_name") val requestedByName: String? = null,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    val reviewers: List<ApiApprovalReviewerDto> = emptyList(),
    @SerialName("review_summary") val reviewSummary: ApiApprovalReviewSummaryDto? = null,
    val settlement: String? = null,
    @SerialName("dispatched_cents") val dispatchedCents: Long? = null,
    @SerialName("pending_dispatch_cents") val pendingDispatchCents: Long? = null,
    val timeline: List<ApiProcurementTimelineDto> = emptyList(),
    val comments: List<ApiProcurementCommentDto> = emptyList(),
    val bills: List<ApiProcurementBillDto> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ApiProcurementBillDto(
    val id: String,
    @SerialName("lineage_id") val lineageId: String? = null,
    val version: Int = 1,
    @SerialName("version_row_id") val versionRowId: String? = null,
    @SerialName("procurement_id") val procurementId: String? = null,
    @SerialName("org_id") val orgId: String? = null,
    @SerialName("vertical_org_id") val verticalOrgId: String? = null,
    @SerialName("file_name") val fileName: String? = null,
    @SerialName("file_type") val fileType: String? = null,
    @SerialName("storage_key") val storageKey: String? = null,
    @SerialName("download_url") val downloadUrl: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("size_bytes") val sizeBytes: Long? = null,
    @SerialName("amount_cents") val amountCents: Long? = null,
    val status: String? = null,
    @SerialName("uploaded_by_user_id") val uploadedByUserId: String? = null,
    val reviewers: List<ApiApprovalReviewerDto> = emptyList(),
    @SerialName("review_summary") val reviewSummary: ApiApprovalReviewSummaryDto? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class ApiProcurementCommentDto(
    val id: String,
    @SerialName("author_user_id") val authorUserId: String? = null,
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("author_email") val authorEmail: String? = null,
    val body: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class ApiProcurementTimelineDto(
    val id: String,
    val kind: String? = null,
    val message: String = "",
    val detail: String? = null,
    @SerialName("actor_user_id") val actorUserId: String? = null,
    @SerialName("actor_name") val actorName: String? = null,
    @SerialName("actor_email") val actorEmail: String? = null,
    @SerialName("occurred_at") val occurredAt: String? = null,
)

@Serializable
data class CreateProcurementRequest(
    @SerialName("vertical_org_id") val verticalOrgId: String,
    val title: String,
    val description: String? = null,
    @SerialName("amount_cents") val amountCents: Long? = null,
    @SerialName("venue_id") val venueId: String? = null,
    @SerialName("event_id") val eventId: String? = null,
)

@Serializable
data class ApiProcurementSummaryDto(
    @SerialName("income_rupees") val incomeRupees: Long = 0,
    @SerialName("available_rupees") val availableRupees: Long = 0,
    @SerialName("pending_dispatch_rupees") val pendingDispatchRupees: Long = 0,
    @SerialName("dispatched_rupees") val dispatchedRupees: Long = 0,
)

@Serializable
data class DispatchAmountRequest(
    @SerialName("amount_cents") val amountCents: Long,
)

@Serializable
data class PatchProcurementRequest(
    val title: String? = null,
    val description: String? = null,
    @SerialName("amount_cents") val amountCents: Long? = null,
    @SerialName("venue_id") val venueId: String? = null,
    @SerialName("event_id") val eventId: String? = null,
)

@Serializable
data class StageAssigneeDto(
    val stage: Int,
    @SerialName("user_id") val userId: String,
)

@Serializable
data class SubmitProcurementRequest(
    @SerialName("stage_assignees") val stageAssignees: List<StageAssigneeDto>,
    @SerialName("optional_reviewer_ids") val optionalReviewerIds: List<String>? = null,
)

@Serializable
data class PresignBillRequest(
    @SerialName("file_name") val fileName: String,
    @SerialName("file_type") val fileType: String,
    @SerialName("amount_cents") val amountCents: Long? = null,
)

@Serializable
data class PresignBillResponse(
    @SerialName("bill_id") val billId: String,
    @SerialName("storage_key") val storageKey: String? = null,
    val url: String,
    val method: String? = null,
    val headers: Map<String, List<String>> = emptyMap(),
    @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable
data class ConfirmBillRequest(
    @SerialName("bill_id") val billId: String,
    @SerialName("file_name") val fileName: String,
    @SerialName("file_type") val fileType: String,
    @SerialName("amount_cents") val amountCents: Long? = null,
)

@Serializable
data class PresignAttachmentRequest(
    val name: String,
    val kind: String? = null,
    @SerialName("content_type") val contentType: String? = null,
    val dimensions: String? = null,
)

@Serializable
data class PresignAttachmentResponse(
    @SerialName("attachment_id") val attachmentId: String,
    @SerialName("storage_key") val storageKey: String,
    val url: String,
    val method: String? = null,
    val headers: Map<String, List<String>> = emptyMap(),
    @SerialName("expires_at") val expiresAt: String? = null,
    val name: String? = null,
    val kind: String? = null,
    @SerialName("content_type") val contentType: String? = null,
    val dimensions: String? = null,
)

@Serializable
data class ConfirmAttachmentRequest(
    @SerialName("attachment_id") val attachmentId: String,
    @SerialName("storage_key") val storageKey: String,
    val name: String,
    val kind: String? = null,
    @SerialName("content_type") val contentType: String? = null,
    val dimensions: String? = null,
)

@Serializable
data class RegistrationListData(
    val registrations: List<ApiRegistrationDto> = emptyList(),
)

@Serializable
data class ApiRegistrationStayDto(
    @SerialName("allotment_id") val allotmentId: String,
    @SerialName("room_id") val roomId: String,
    val status: String = "CONFIRMED",
    val source: String = "PARTNER",
    @SerialName("check_in_at") val checkInAt: String? = null,
    @SerialName("check_out_at") val checkOutAt: String? = null,
)

@Serializable
data class ApiRegistrationDto(
    val email: String,
    val name: String,
    val phone: String? = null,
    val category: String = "",
    @SerialName("conference_role") val conferenceRole: String? = null,
    val status: String = "pending",
    @SerialName("registration_transaction_ids") val registrationTransactionIds: List<String> = emptyList(),
    val stay: ApiRegistrationStayDto? = null,
)

@Serializable
data class ApiRevenueMoneyDto(
    val payments: Int = 0,
    val amount: Long = 0,
    val gst: Long = 0,
    @SerialName("amount_with_gst") val amountWithGst: Long = 0,
)

@Serializable
data class ApiPurposeRevenueDto(
    val purpose: String = "",
    val payments: Int = 0,
    val amount: Long = 0,
    val gst: Long = 0,
    @SerialName("amount_with_gst") val amountWithGst: Long = 0,
)

@Serializable
data class ApiCategoryRevenueDto(
    val category: String = "",
    val payments: Int = 0,
    val amount: Long = 0,
    val gst: Long = 0,
    @SerialName("amount_with_gst") val amountWithGst: Long = 0,
)

@Serializable
data class ApiRevenueReceiptDto(
    val purpose: String = "",
    val category: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String? = null,
    @SerialName("transaction_id") val transactionId: String = "",
    val amount: Long = 0,
    val gst: Long = 0,
    @SerialName("amount_with_gst") val amountWithGst: Long = 0,
    @SerialName("paid_at") val paidAt: String = "",
)

@Serializable
data class ApiRevenueDto(
    val currency: String = "INR",
    val earned: ApiRevenueMoneyDto = ApiRevenueMoneyDto(),
    @SerialName("by_purpose") val byPurpose: List<ApiPurposeRevenueDto> = emptyList(),
    @SerialName("registration_by_category") val registrationByCategory: List<ApiCategoryRevenueDto> = emptyList(),
    val receipts: List<ApiRevenueReceiptDto> = emptyList(),
    val failed: ApiRevenueMoneyDto = ApiRevenueMoneyDto(),
)

@Serializable
data class ApiSyncReportDto(
    val pending: Int = 0,
    val done: Int = 0,
    val total: Int = 0,
    val registrations: List<ApiRegistrationDto> = emptyList(),
    val revenue: ApiRevenueDto? = null,
)

