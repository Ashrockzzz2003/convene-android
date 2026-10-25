package com.ashapps.convene.data.remote

import com.ashapps.convene.data.model.AccommodationGuest
import com.ashapps.convene.data.model.AccommodationPool
import com.ashapps.convene.data.model.AccommodationPoolStatus
import com.ashapps.convene.data.model.AccommodationRoom
import com.ashapps.convene.data.model.AccommodationRoomGender
import com.ashapps.convene.data.model.AccommodationRoomType
import com.ashapps.convene.data.model.ApprovalDecisionStatus
import com.ashapps.convene.data.model.ApprovalReviewSummary
import com.ashapps.convene.data.model.ApprovalReviewer
import com.ashapps.convene.data.model.ApprovalReviewerKind
import com.ashapps.convene.data.model.CabRequest
import com.ashapps.convene.data.model.CabType
import com.ashapps.convene.data.model.CampusLocation
import com.ashapps.convene.data.model.ChangeRequestIntent
import com.ashapps.convene.data.model.EntryKind
import com.ashapps.convene.data.model.EventEntry
import com.ashapps.convene.data.model.EventSpeaker
import com.ashapps.convene.data.model.FinanceBill
import com.ashapps.convene.data.model.FinanceComment
import com.ashapps.convene.data.model.FinanceProcurement
import com.ashapps.convene.data.model.FinanceSettlement
import com.ashapps.convene.data.model.FinanceTimelineEvent
import com.ashapps.convene.data.model.FinanceWorkflowStatus
import com.ashapps.convene.data.model.BillStatus
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.Money
import com.ashapps.convene.data.model.OrgMembership
import com.ashapps.convene.data.model.LegChangeRequest
import com.ashapps.convene.data.model.LegSchedule
import com.ashapps.convene.data.model.LegStatus
import com.ashapps.convene.data.model.Poster
import com.ashapps.convene.data.model.PosterAttachment
import com.ashapps.convene.data.model.PosterAttachmentDownload
import com.ashapps.convene.data.model.PosterAttachmentKind
import com.ashapps.convene.data.model.PosterComment
import com.ashapps.convene.data.model.PosterStatus
import com.ashapps.convene.data.model.PosterTimelineEvent
import com.ashapps.convene.data.model.PosterTimelineKind
import com.ashapps.convene.data.model.PosterType
import com.ashapps.convene.data.model.RegisteredAttendee
import com.ashapps.convene.data.model.RoomAllotment
import com.ashapps.convene.data.model.SelfAccommodationState
import com.ashapps.convene.data.model.SelfAccommodationStatus
import com.ashapps.convene.data.model.StaffAllotment
import com.ashapps.convene.data.model.StaffAssignment
import com.ashapps.convene.data.model.ConferenceRole
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StaffOrgMembership
import com.ashapps.convene.data.model.StaffOrgRole
import com.ashapps.convene.data.model.StatusCategory
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.model.StatusSeverity
import com.ashapps.convene.data.model.StatusSource
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.StatusTargetType
import com.ashapps.convene.data.model.StatusUpdateEntry
import com.ashapps.convene.data.model.TransportDerivedStatus
import com.ashapps.convene.data.model.TransportFleetAssignment
import com.ashapps.convene.data.model.TransportLocation
import com.ashapps.convene.data.model.TripLeg
import com.ashapps.convene.data.model.deskName
import com.ashapps.convene.data.model.deriveTransportStatus
import com.ashapps.convene.data.model.User
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueDetail
import com.ashapps.convene.data.model.VenueEvent
import com.ashapps.convene.data.model.VenueStatusUpdate
import com.ashapps.convene.data.model.WorkStatus
import java.time.Instant
import java.util.UUID

fun ApiUserDto.toUser(): User = User(
    id = id,
    email = email,
    isPlatformAdministrator = isPlatformAdministrator,
    isGeneralAdmin = isGeneralAdmin,
    memberships = memberships.map {
        OrgMembership(orgId = it.orgId, orgSlug = it.orgSlug, role = it.role)
    },
)

fun ApiVenueDto.toVenue(): Venue {
    val placeholderStatus = VenueStatusUpdate(
        message = description?.takeIf { it.isNotBlank() } ?: "No recent updates",
        category = StatusCategory.INFO,
        createdAt = System.currentTimeMillis(),
    )
    return Venue(
        id = UUID.fromString(id),
        orgId = orgId,
        name = name,
        description = description.orEmpty(),
        venueType = OrgCatalog.venueTypeForOrgId(orgId),
        latestStatusUpdate = placeholderStatus,
        itemCount = 0,
        financeItemCount = 0,
        designItemCount = 0,
        isHidden = isHidden,
    )
}

fun ApiVenueDto.toVenueDetail(): VenueDetail =
    VenueDetail(venue = toVenue(), events = emptyList())

fun ApiStaffAllotmentDto.toStaffAllotment(userId: String? = null): StaffAllotment =
    StaffAllotment(
        id = UUID.fromString(id),
        orgId = orgId,
        orgMemberId = orgMemberId,
        targetType = targetType,
        targetId = UUID.fromString(targetId),
        venueId = venueId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        title = title,
        description = description,
        status = status.toWorkStatus(),
        userId = userId,
    )

fun ApiStaffUserDto.toStaffMember(): StaffMember =
    StaffMember(
        id = UUID.fromString(id),
        name = name,
        email = email,
        phone = phone,
        category = (type ?: category).toStaffCategory() ?: inferStaffCategory(email),
        conferenceRole = conferenceRole.toConferenceRole(),
        affiliation = affiliation?.trim()?.takeIf { it.isNotEmpty() },
        demoPassword = demoPassword,
        memberships = orgs.mapNotNull { org ->
            val vertical = org.orgSlug.toVerticalOrNull() ?: return@mapNotNull null
            StaffOrgMembership(
                vertical = vertical,
                role = org.role.toStaffOrgRoleOrNull() ?: StaffOrgRole.MEMBER,
            )
        },
        isGeneralAdmin = isGeneralAdmin,
        isPlatformAdmin = isPlatformAdministrator,
    )

fun String?.toStaffCategory(): StaffCategory? = when (this?.trim()?.uppercase()) {
    "STUDENT" -> StaffCategory.STUDENT
    "FACULTY", "COLLEGE", "COLLEGE_STAFF" -> StaffCategory.FACULTY
    "INDUSTRY" -> StaffCategory.INDUSTRY
    "OTHER" -> StaffCategory.OTHER
    else -> null
}

fun StaffCategory.toApiValue(): String = name

fun String?.toConferenceRole(): ConferenceRole? =
    this?.trim()?.uppercase()?.let { key -> ConferenceRole.entries.firstOrNull { it.name == key } }

/** Client heuristic when the staff API omits type. */
fun inferStaffCategory(email: String): StaffCategory {
    val normalized = email.trim().lowercase()
    return when {
        normalized.contains("student.") ||
            normalized.contains("@student") ||
            normalized.startsWith("student") -> StaffCategory.STUDENT
        normalized.contains("@vendor") ||
            normalized.contains("vendor.") -> StaffCategory.OTHER
        normalized.contains("industry") ||
            normalized.contains("@corp") -> StaffCategory.INDUSTRY
        normalized.contains("@amrita") ||
            normalized.endsWith(".edu") ||
            normalized.endsWith(".ac.in") -> StaffCategory.FACULTY
        else -> StaffCategory.OTHER
    }
}

fun String.toVerticalOrNull(): Vertical? = when (lowercase()) {
    "hall" -> Vertical.HALL
    "pr" -> Vertical.PR
    "food" -> Vertical.FOOD
    "sponsor" -> Vertical.SPONSOR
    "transport" -> Vertical.TRANSPORT
    "accommodation" -> Vertical.ACCOMMODATION
    "finance" -> Vertical.FINANCE
    "design" -> Vertical.DESIGN
    else -> null
}

fun String?.toStaffOrgRoleOrNull(): StaffOrgRole? = when (this?.trim()?.lowercase()) {
    "admin" -> StaffOrgRole.ADMIN
    "member" -> StaffOrgRole.MEMBER
    else -> null
}

fun StaffOrgRole.toApiValue(): String = when (this) {
    StaffOrgRole.ADMIN -> "admin"
    StaffOrgRole.MEMBER -> "member"
}

fun Vertical.toOrgSlug(): com.ashapps.convene.access.AccessRules.OrgSlug? = when (this) {
    Vertical.HALL -> com.ashapps.convene.access.AccessRules.OrgSlug.Hall
    Vertical.PR -> com.ashapps.convene.access.AccessRules.OrgSlug.Pr
    Vertical.FOOD -> com.ashapps.convene.access.AccessRules.OrgSlug.Food
    Vertical.SPONSOR -> com.ashapps.convene.access.AccessRules.OrgSlug.Sponsor
    Vertical.TRANSPORT -> com.ashapps.convene.access.AccessRules.OrgSlug.Transport
    Vertical.ACCOMMODATION -> com.ashapps.convene.access.AccessRules.OrgSlug.Accommodation
    Vertical.FINANCE -> com.ashapps.convene.access.AccessRules.OrgSlug.Finance
    Vertical.DESIGN -> com.ashapps.convene.access.AccessRules.OrgSlug.Design
}

fun WorkStatus.toApiValue(): String = when (this) {
    WorkStatus.UPCOMING -> "upcoming"
    WorkStatus.ONGOING -> "active"
    WorkStatus.AT_RISK -> "at_risk"
    WorkStatus.COMPLETED -> "done"
    WorkStatus.CANCELLED -> "cancelled"
}

fun String?.toWorkStatus(): WorkStatus = when (this?.lowercase()?.replace('-', '_')) {
    "ongoing", "active" -> WorkStatus.ONGOING
    "at_risk", "atrisk" -> WorkStatus.AT_RISK
    "completed", "done" -> WorkStatus.COMPLETED
    "cancelled", "canceled" -> WorkStatus.CANCELLED
    else -> WorkStatus.UPCOMING
}

fun StaffAllotment.toStaffAssignment(): StaffAssignment {
    val staffUuid = userId?.let { runCatching { UUID.fromString(it) }.getOrNull() }
        ?: UUID.nameUUIDFromBytes(orgMemberId.toByteArray())
    return StaffAssignment(
        id = id,
        staffId = staffUuid,
        target = StatusTarget(
            type = targetType.toStatusTargetType(),
            id = targetId,
        ),
        role = title,
        notes = description,
        status = status,
    )
}

fun StatusTargetType.toApiTargetType(): String = when (this) {
    StatusTargetType.VENUE -> "venue"
    StatusTargetType.EVENT -> "event"
    StatusTargetType.TRANSPORT -> "transport_request"
    StatusTargetType.ACCOMMODATION_POOL -> "accommodation_pool"
    StatusTargetType.ACCOMMODATION_ROOM -> "accommodation_room"
    StatusTargetType.POSTER -> "poster"
    else -> name.lowercase()
}

fun String?.toStatusTargetType(): StatusTargetType = when (this?.lowercase()) {
    "venue" -> StatusTargetType.VENUE
    "event" -> StatusTargetType.EVENT
    "transport_request" -> StatusTargetType.TRANSPORT
    "accommodation_pool" -> StatusTargetType.ACCOMMODATION_POOL
    "accommodation_room" -> StatusTargetType.ACCOMMODATION_ROOM
    "poster" -> StatusTargetType.POSTER
    else -> StatusTargetType.VENUE
}

fun StatusCategory.toApiValue(): String = name

fun String?.toStatusCategory(): StatusCategory = when (this?.uppercase()) {
    "WARNING" -> StatusCategory.WARNING
    "BLOCKER", "BLOCKED" -> StatusCategory.BLOCKER
    "FINANCE" -> StatusCategory.FINANCE
    "ACCOMMODATION" -> StatusCategory.ACCOMMODATION
    "TRANSPORT" -> StatusCategory.TRANSPORT
    else -> StatusCategory.INFO
}

fun StatusSeverity.toApiValue(): String = name

fun String?.toStatusSeverity(): StatusSeverity = when (this?.uppercase()) {
    "MEDIUM" -> StatusSeverity.MEDIUM
    "HIGH" -> StatusSeverity.HIGH
    "CRITICAL" -> StatusSeverity.CRITICAL
    else -> StatusSeverity.LOW
}

fun String?.toStatusSource(): StatusSource = when (this?.uppercase()) {
    "AI_GENERATED" -> StatusSource.AI_GENERATED
    else -> StatusSource.MANUAL
}

fun parseApiInstantMillis(value: String?): Long {
    if (value.isNullOrBlank()) return System.currentTimeMillis()
    return runCatching { Instant.parse(value).toEpochMilli() }.getOrElse {
        System.currentTimeMillis()
    }
}

fun Long.toApiInstant(): String =
    Instant.ofEpochMilli(this).toString()

fun ApiStatusUpdateDto.toStatusUpdateEntry(): StatusUpdateEntry =
    StatusUpdateEntry(
        id = UUID.fromString(id),
        target = StatusTarget(targetType.toStatusTargetType(), UUID.fromString(targetId)),
        message = message,
        category = category.toStatusCategory(),
        severity = severity.toStatusSeverity(),
        source = source.toStatusSource(),
        title = title,
        orgId = orgId,
        authorUserId = authorUserId,
        authorName = authorName?.takeIf { it.isNotBlank() },
        authorEmail = authorEmail?.takeIf { it.isNotBlank() },
        createdAt = parseApiInstantMillis(createdAt),
        updatedAt = parseApiInstantMillis(updatedAt ?: createdAt),
    )

fun ApiStatusUpdateDto.toVenueStatusUpdate(): VenueStatusUpdate =
    VenueStatusUpdate(
        message = message,
        category = category.toStatusCategory(),
        createdAt = parseApiInstantMillis(createdAt),
    )

fun ApiTransportFleetDto.toFleet(): TransportFleetAssignment =
    TransportFleetAssignment(
        registrationNumber = registrationNumber,
        driverName = driverName,
        driverContact = driverContact,
        carModel = carModel,
    )

fun String?.toLegStatus(): LegStatus = when (this?.uppercase()) {
    "ALLOTTED" -> LegStatus.ALLOTTED
    "DONE" -> LegStatus.DONE
    "CANCELLED" -> LegStatus.CANCELLED
    else -> LegStatus.SCHEDULED
}

fun String?.toTransportLocation(): TransportLocation =
    TransportLocation.entries.firstOrNull { it.name == this?.uppercase() } ?: TransportLocation.AIRPORT

fun String?.toCampusLocation(): CampusLocation =
    CampusLocation.entries.firstOrNull { it.name == this?.uppercase() } ?: CampusLocation.COLLEGE

fun String?.toCabType(): CabType? = CabType.entries.firstOrNull { it.name == this?.uppercase() }

fun ScheduleTransportLeg.toLegSchedule(): LegSchedule =
    LegSchedule(
        location = location.toTransportLocation(),
        expectedAt = parseApiInstantMillis(expectedAt),
        mapsUrl = mapsUrl?.takeIf { it.isNotBlank() },
        campusLocation = campusLocation?.toCampusLocation(),
    )

fun String?.toChangeRequestIntent(): ChangeRequestIntent? = when (this?.uppercase()) {
    "CANCEL" -> ChangeRequestIntent.CANCEL
    "RESCHEDULE" -> ChangeRequestIntent.RESCHEDULE
    else -> null
}

fun ApiTransportChangeRequestDto.toLegChangeRequest(): LegChangeRequest? {
    val intent = intent.toChangeRequestIntent() ?: return null
    return LegChangeRequest(
        intent = intent,
        message = message.trim(),
        proposedSchedule = proposedSchedule?.toLegSchedule(),
        requestedAt = parseApiInstantMillis(requestedAt),
    )
}

fun ApiTransportLegDto.toTripLeg(): TripLeg =
    TripLeg(
        status = status.toLegStatus(),
        location = location.toTransportLocation(),
        mapsUrl = mapsUrl?.takeIf { it.isNotBlank() },
        expectedAt = parseApiInstantMillis(expectedAt),
        campusLocation = campusLocation.toCampusLocation(),
        cabType = cabType.toCabType(),
        fleet = fleet?.toFleet(),
        distanceKm = distanceKm,
        cancellationReason = cancellationReason?.takeIf { it.isNotBlank() },
        changeRequest = changeRequest?.toLegChangeRequest(),
    )

fun ApiTransportDto.toCabRequest(): CabRequest {
    val pickupLeg = pickup?.toTripLeg()
    val dropLeg = drop?.toTripLeg()
    return CabRequest(
        id = UUID.fromString(id),
        guestName = guestName,
        guestEmail = guestEmail,
        guestType = type.toStaffCategory(),
        conferenceRole = conferenceRole.toConferenceRole(),
        notes = notes?.takeIf { it.isNotBlank() },
        orgId = orgId,
        status = TransportDerivedStatus.entries.firstOrNull { it.name == derivedStatus?.uppercase() }
            ?: deriveTransportStatus(pickupLeg, dropLeg),
        pickup = pickupLeg,
        drop = dropLeg,
    )
}

fun String?.toAccommodationPoolStatus(): AccommodationPoolStatus = when (this?.uppercase()) {
    "FILLING_FAST" -> AccommodationPoolStatus.FILLING_FAST
    "FULL" -> AccommodationPoolStatus.FULL
    "ATTENTION" -> AccommodationPoolStatus.ATTENTION
    else -> AccommodationPoolStatus.READY
}

fun String?.toAccommodationRoomType(): AccommodationRoomType = when (this?.uppercase()) {
    "SINGLE" -> AccommodationRoomType.SINGLE
    "TRIPLE" -> AccommodationRoomType.TRIPLE
    "DORMITORY" -> AccommodationRoomType.DORMITORY
    "SUITE" -> AccommodationRoomType.SUITE
    else -> AccommodationRoomType.TWIN
}

fun String?.toSelfAccommodationState(): SelfAccommodationState = when (this?.uppercase()) {
    "REQUESTED" -> SelfAccommodationState.REQUESTED
    "ALLOTTED" -> SelfAccommodationState.ALLOTTED
    else -> SelfAccommodationState.NOT_REQUESTED
}

fun ApiBedAllotmentDto.toRoomAllotment(): RoomAllotment =
    RoomAllotment(
        id = UUID.fromString(id),
        guest = AccommodationGuest(
            id = userId?.let { runCatching { UUID.fromString(it) }.getOrNull() } ?: UUID.randomUUID(),
            name = guestName,
            email = guestEmail,
            phone = guestPhone?.takeIf { it.isNotBlank() },
        ),
        allottedAt = parseApiInstantMillis(allottedAt),
        notes = notes,
        checkInAt = checkInAt?.let { parseApiInstantMillis(it) },
        checkOutAt = checkOutAt?.let { parseApiInstantMillis(it) },
    )

fun ApiAccommodationRoomDto.toAccommodationRoom(): AccommodationRoom =
    AccommodationRoom(
        id = UUID.fromString(id),
        number = number,
        floor = floor.orEmpty(),
        type = roomType.toAccommodationRoomType(),
        capacity = capacity,
        notes = notes.orEmpty(),
        gender = gender.toAccommodationRoomGender(),
        ac = ac,
        allotments = allotments.map { it.toRoomAllotment() },
    )

fun String?.toAccommodationRoomGender(): AccommodationRoomGender? = when (this?.uppercase()) {
    "MALE" -> AccommodationRoomGender.MALE
    "FEMALE" -> AccommodationRoomGender.FEMALE
    else -> null
}

fun ApiAccommodationPoolDto.toAccommodationPool(): AccommodationPool {
    val mappedRooms = rooms.map { it.toAccommodationRoom() }
    val open = mappedRooms.sumOf { it.availableBeds }
    val latest = latestStatus?.message
        ?: when {
            mappedRooms.isEmpty() -> "No rooms yet"
            open <= 0 -> "Fully allotted"
            else -> "$open bed${if (open == 1) "" else "s"} open"
        }
    return AccommodationPool(
        id = UUID.fromString(id),
        name = name,
        location = location.orEmpty(),
        status = status.toAccommodationPoolStatus(),
        latestStatus = latest,
        rooms = mappedRooms,
    )
}

fun ApiSelfAccommodationDto.toSelfAccommodationStatus(): SelfAccommodationStatus =
    SelfAccommodationStatus(
        state = state.toSelfAccommodationState(),
        poolName = poolName,
        roomNumber = roomNumber,
        allotmentId = allotmentId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        checkInAt = checkInAt?.let { parseApiInstantMillis(it) },
        checkOutAt = checkOutAt?.let { parseApiInstantMillis(it) },
    )

fun ApiEventSpeakerDto.toEventSpeaker(): EventSpeaker =
    EventSpeaker(
        id = UUID.fromString(id),
        name = name,
        email = email,
        title = title,
        transportStatus = transport?.status ?: "NONE",
        accommodationState = accommodation?.state ?: "NOT_REQUESTED",
        poolName = accommodation?.poolName,
        roomNumber = accommodation?.roomNumber,
    )

fun ApiEventDto.toVenueEvent(): VenueEvent {
    val mappedSpeakers = speakers.map { it.toEventSpeaker() }
    return VenueEvent(
        id = UUID.fromString(id),
        venueId = UUID.fromString(venueId),
        name = name,
        description = description.orEmpty(),
        startTime = parseApiInstantMillis(startAt),
        endTime = parseApiInstantMillis(endAt),
        speakerCount = if (speakerCount > 0) speakerCount else mappedSpeakers.size,
        statusSummary = statusSummary?.takeIf { it.isNotBlank() }
            ?: latestStatus?.message.orEmpty(),
        speakers = mappedSpeakers,
    )
}

fun ApiEventDto.toHubEventItem(): HubEventItem =
    HubEventItem(
        event = toVenueEvent(),
        venueName = venueName.orEmpty().ifBlank { "Venue" },
    )

fun ApiEventRegistrationDto.toRegisteredAttendee(fallbackEventId: UUID): RegisteredAttendee =
    RegisteredAttendee(
        id = UUID.fromString(id),
        eventId = eventId?.let { runCatching { UUID.fromString(it) }.getOrNull() } ?: fallbackEventId,
        name = name,
        email = email,
        organization = organization,
    )

fun ApiEventEntryDto.toEventEntry(): EventEntry =
    EventEntry(
        id = UUID.fromString(id),
        eventId = UUID.fromString(eventId),
        kind = if (kind.equals("REGISTERED", ignoreCase = true)) EntryKind.REGISTERED else EntryKind.AD_HOC,
        registeredAttendeeId = registrationId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        attendeeName = attendeeName,
        email = email,
        organization = organization,
        gateNote = gateNote,
        enteredBy = enteredBy.orEmpty().ifBlank { "Gate" },
        enteredAt = parseApiInstantMillis(enteredAt),
        updatedAt = parseApiInstantMillis(updatedAt ?: enteredAt),
    )

fun String?.toApprovalReviewerKind(): ApprovalReviewerKind = when (this?.uppercase()) {
    "PR_ADMIN" -> ApprovalReviewerKind.PR_ADMIN
    "MANDATORY" -> ApprovalReviewerKind.MANDATORY
    "OPTIONAL" -> ApprovalReviewerKind.OPTIONAL
    else -> ApprovalReviewerKind.UNKNOWN
}

fun String?.toApprovalDecisionStatus(): ApprovalDecisionStatus = when (this?.uppercase()) {
    "APPROVED" -> ApprovalDecisionStatus.APPROVED
    "REJECTED" -> ApprovalDecisionStatus.REJECTED
    else -> ApprovalDecisionStatus.PENDING
}

fun ApiApprovalReviewerDto.toApprovalReviewer(): ApprovalReviewer {
    val resolvedName = name?.takeIf { it.isNotBlank() }
        ?: listOfNotNull(orgSlug, roleName).joinToString(" · ").ifBlank { "Open slot" }
    return ApprovalReviewer(
        userId = userId?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?: com.ashapps.convene.access.AccessRules.OPEN_SLOT_USER_ID,
        name = resolvedName,
        email = email?.takeIf { it.isNotBlank() },
        kind = kind.toApprovalReviewerKind(),
        status = status.toApprovalDecisionStatus(),
        reason = reason,
        decidedAt = decidedAt?.let { parseExpiresAtMillis(it) },
        orgSlug = orgSlug,
        roleName = roleName,
        stage = stage,
    )
}

fun ApiApprovalReviewSummaryDto.toApprovalReviewSummary(): ApprovalReviewSummary =
    ApprovalReviewSummary(
        prAdminApprovalRequired = prAdminApprovalRequired,
        prAdminApproved = prAdminApproved,
        currentStage = currentStage,
        mandatoryDone = mandatoryDone,
        financeApproved = financeApproved,
        verticalSkipped = verticalSkipped,
    )

fun String?.toPosterType(): PosterType = runCatching {
    PosterType.valueOf(this?.uppercase() ?: "BANNER")
}.getOrDefault(PosterType.BANNER)

fun String?.toPosterStatus(): PosterStatus = runCatching {
    PosterStatus.valueOf(this?.uppercase() ?: "DRAFT")
}.getOrDefault(PosterStatus.DRAFT)

fun String?.toPosterAttachmentKind(): PosterAttachmentKind = when (this?.uppercase()) {
    "PDF" -> PosterAttachmentKind.PDF
    "VECTOR" -> PosterAttachmentKind.VECTOR
    else -> PosterAttachmentKind.IMAGE
}

fun String?.toPosterTimelineKind(): PosterTimelineKind = when (this?.uppercase()) {
    "EDITED" -> PosterTimelineKind.EDITED
    "VERSION_UPLOADED" -> PosterTimelineKind.VERSION_UPLOADED
    "STATUS_CHANGED" -> PosterTimelineKind.STATUS_CHANGED
    "COMMENT_ADDED" -> PosterTimelineKind.COMMENT_ADDED
    "REVIEW_RECORDED" -> PosterTimelineKind.REVIEW_RECORDED
    else -> PosterTimelineKind.CREATED
}

fun formatSizeLabel(bytes: Long?): String {
    if (bytes == null || bytes <= 0) return ""
    val kb = bytes / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    return "%.1f MB".format(kb / 1024.0)
}

fun ApiPosterAttachmentDto.toPosterAttachment(version: Int): PosterAttachment =
    PosterAttachment(
        id = runCatching { UUID.fromString(id) }.getOrElse { UUID.randomUUID() },
        name = name,
        kind = kind.toPosterAttachmentKind(),
        version = version,
        sizeLabel = formatSizeLabel(sizeBytes),
        sizeBytes = sizeBytes,
        dimensions = dimensions,
        uploadedBy = uploadedBy.orEmpty(),
        downloadUrl = downloadUrl,
        expiresAt = parseExpiresAtMillis(expiresAt),
    )

fun ApiPosterAttachmentDownloadDto.toPosterAttachmentDownload(): PosterAttachmentDownload =
    PosterAttachmentDownload(
        id = UUID.fromString(id),
        name = name,
        kind = kind.toPosterAttachmentKind(),
        downloadUrl = downloadUrl.orEmpty(),
        expiresAt = parseExpiresAtMillis(expiresAt),
    )

fun ApiPosterCommentDto.toPosterComment(version: Int = 1): PosterComment =
    PosterComment(
        id = runCatching { UUID.fromString(id) }.getOrElse { UUID.randomUUID() },
        authorName = authorName.orEmpty().ifBlank { "User" },
        authorEmail = authorEmail?.takeIf { it.isNotBlank() },
        body = body,
        version = version,
        createdAt = parseApiInstantMillis(createdAt),
    )

fun ApiPosterTimelineDto.toPosterTimelineEvent(): PosterTimelineEvent =
    PosterTimelineEvent(
        id = runCatching { UUID.fromString(id) }.getOrElse { UUID.randomUUID() },
        kind = kind.toPosterTimelineKind(),
        message = message,
        detail = detail,
        actorName = actorName?.takeIf { it.isNotBlank() },
        actorEmail = actorEmail?.takeIf { it.isNotBlank() },
        occurredAt = parseApiInstantMillis(occurredAt),
    )

fun ApiPosterDto.toPoster(): Poster {
    val versionNum = version
    return Poster(
        id = UUID.fromString(id),
        title = title,
        details = details.orEmpty(),
        posterType = posterType.toPosterType(),
        audienceType = audienceType?.takeIf { it.isNotBlank() },
        status = status.toPosterStatus(),
        venueName = venueName.orEmpty(),
        eventName = eventName,
        orgId = orgId,
        venueId = venueId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        eventId = eventId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        requestedBy = "",
        requestedByUserId = requestedByUserId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        assignedDesigner = assignedDesigner,
        rejectionReason = rejectionReason,
        version = versionNum,
        dueAt = dueAt?.let { parseExpiresAtMillis(it) },
        attachments = attachments.map { it.toPosterAttachment(versionNum) },
        comments = comments.map { it.toPosterComment(versionNum) },
        timeline = timeline.map { it.toPosterTimelineEvent() },
        reviewers = reviewers.map { it.toApprovalReviewer() },
        reviewSummary = reviewSummary?.toApprovalReviewSummary(),
        updatedAt = parseApiInstantMillis(updatedAt ?: createdAt),
    )
}

fun String?.toFinanceWorkflowStatus(): FinanceWorkflowStatus = when (this?.uppercase()) {
    "IN_REVIEW", "PENDING_APPROVAL" -> FinanceWorkflowStatus.IN_REVIEW
    "APPROVED" -> FinanceWorkflowStatus.APPROVED
    "REJECTED" -> FinanceWorkflowStatus.REJECTED
    "CANCELLED" -> FinanceWorkflowStatus.CANCELLED
    else -> FinanceWorkflowStatus.DRAFT
}

fun String?.toBillStatus(): BillStatus = when (this?.uppercase()) {
    "IN_REVIEW", "SUBMITTED" -> BillStatus.IN_REVIEW
    "APPROVED", "PAID" -> BillStatus.APPROVED
    "REJECTED" -> BillStatus.REJECTED
    "CANCELLED" -> BillStatus.CANCELLED
    else -> BillStatus.DRAFT
}

fun ApiProcurementCommentDto.toFinanceComment(): FinanceComment =
    FinanceComment(
        id = runCatching { UUID.fromString(id) }.getOrElse { UUID.randomUUID() },
        authorName = authorName.orEmpty().ifBlank { "Someone" },
        authorEmail = authorEmail?.takeIf { it.isNotBlank() },
        body = body,
        createdAt = parseApiInstantMillis(createdAt),
    )

fun ApiProcurementTimelineDto.toFinanceTimelineEvent(): FinanceTimelineEvent =
    FinanceTimelineEvent(
        id = runCatching { UUID.fromString(id) }.getOrElse { UUID.randomUUID() },
        title = message.ifBlank { kind.orEmpty() },
        detail = detail,
        actorName = actorName?.takeIf { it.isNotBlank() },
        actorEmail = actorEmail?.takeIf { it.isNotBlank() },
        occurredAt = parseApiInstantMillis(occurredAt),
    )

fun ApiProcurementBillDto.toFinanceBill(): FinanceBill =
    FinanceBill(
        id = UUID.fromString(id),
        lineageId = (lineageId ?: id).let { runCatching { UUID.fromString(it) }.getOrNull() },
        version = version.coerceAtLeast(1),
        procurementId = procurementId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        billNumber = fileName.orEmpty(),
        fileName = fileName.orEmpty(),
        mimeType = fileType,
        vendorName = "",
        amount = Money.fromCents(amountCents),
        status = status.toBillStatus(),
        downloadUrl = downloadUrl,
        expiresAt = expiresAt?.let { parseExpiresAtMillis(it) },
        issuedAt = parseApiInstantMillis(createdAt),
        dueAt = parseApiInstantMillis(updatedAt ?: createdAt),
        reviewers = reviewers.map { it.toApprovalReviewer() },
        reviewSummary = reviewSummary?.toApprovalReviewSummary(),
    )

fun ApiProcurementDto.toFinanceProcurement(): FinanceProcurement {
    val mappedBills = bills.map { it.toFinanceBill() }
    val verticalSlug = verticalOrgId?.let { OrgCatalog.byOrgId[it]?.apiValue }.orEmpty()
    return FinanceProcurement(
        id = UUID.fromString(id),
        title = title,
        purpose = description.orEmpty(),
        verticalOrgId = verticalOrgId,
        orgId = orgId,
        category = deskName(verticalSlug).ifBlank { "Procurement" },
        venueId = venueId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        eventId = eventId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        venueName = venueName.orEmpty(),
        eventName = eventName,
        requestedBy = requestedByName.orEmpty(),
        requestedByUserId = requestedByUserId?.let { runCatching { UUID.fromString(it) }.getOrNull() },
        vendorName = "",
        amount = Money.fromCents(amountCents),
        status = status.toFinanceWorkflowStatus(),
        rejectionReason = rejectionReason,
        comments = comments.map { it.toFinanceComment() },
        timeline = timeline.map { it.toFinanceTimelineEvent() },
        linkedBillIds = mappedBills.map { it.id },
        bills = mappedBills,
        reviewers = reviewers.map { it.toApprovalReviewer() },
        reviewSummary = reviewSummary?.toApprovalReviewSummary(),
        settlement = settlement.toFinanceSettlement(),
        dispatchedCents = dispatchedCents,
        pendingDispatchCents = pendingDispatchCents,
    )
}

fun String?.toFinanceSettlement(): FinanceSettlement = when (this?.lowercase()) {
    "pending_dispatch" -> FinanceSettlement.PENDING_DISPATCH
    "partially_dispatched" -> FinanceSettlement.PARTIALLY_DISPATCHED
    "dispatched" -> FinanceSettlement.DISPATCHED
    else -> FinanceSettlement.NONE
}
