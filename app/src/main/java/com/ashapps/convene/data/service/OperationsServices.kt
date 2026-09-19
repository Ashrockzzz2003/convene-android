package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private fun uuid(value: String): UUID = UUID.fromString(value)

interface StaffService {
    suspend fun listMembers(query: String? = null, category: StaffCategory? = null): List<StaffMember>
    suspend fun saveMember(member: StaffMember)
    suspend fun deleteMember(id: UUID)
    suspend fun assignments(target: StatusTarget): List<StaffAssignment>
    suspend fun saveAssignment(assignment: StaffAssignment)
    suspend fun deleteAssignment(id: UUID)
}

@Singleton
class MockStaffService @Inject constructor() : StaffService {
    private val lock = Mutex()
    private val members = mutableListOf(
        StaffMember(uuid("51100001-0000-4000-8000-000000000001"), "Meera S.", "meera@amrita.edu", "+91 90000 00001", StaffCategory.COLLEGE_STAFF, setOf(Vertical.HALL, Vertical.PR)),
        StaffMember(uuid("51100002-0000-4000-8000-000000000002"), "Ravi K.", "ravi@student.amrita.edu", "+91 90000 00002", StaffCategory.STUDENT, setOf(Vertical.HALL, Vertical.TRANSPORT)),
        StaffMember(uuid("51100003-0000-4000-8000-000000000003"), "Anita Joseph", "anita@vendor.example", null, StaffCategory.OTHER, setOf(Vertical.FOOD)),
    )
    private val storedAssignments = mutableListOf(
        StaffAssignment(uuid("51200001-0000-4000-8000-000000000001"), members[0].id, StatusTarget(StatusTargetType.VENUE, MockVenueCatalog.hallId), "Venue lead", WorkStatus.ONGOING),
        StaffAssignment(uuid("51200002-0000-4000-8000-000000000002"), members[1].id, StatusTarget(StatusTargetType.VENUE, MockVenueCatalog.hallId), "Stage crew"),
    )

    override suspend fun listMembers(query: String?, category: StaffCategory?) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val q = query.orEmpty().trim()
        members.filter { category == null || it.category == category }
            .filter { q.isBlank() || it.name.contains(q, true) || it.email.contains(q, true) }
            .sortedBy { it.name.lowercase() }
    }
    override suspend fun saveMember(member: StaffMember) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        require(members.none { it.id != member.id && it.email.equals(member.email, true) }) { "A staff member with this email already exists." }
        val index = members.indexOfFirst { it.id == member.id }
        if (index < 0) members += member else members[index] = member
    }
    override suspend fun deleteMember(id: UUID) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        check(members.removeAll { it.id == id }) { "That staff record could not be found." }
        storedAssignments.removeAll { it.staffId == id }
        Unit
    }
    override suspend fun assignments(target: StatusTarget) = lock.withLock { storedAssignments.filter { it.target == target } }
    override suspend fun saveAssignment(assignment: StaffAssignment) = lock.withLock {
        require(members.any { it.id == assignment.staffId })
        val index = storedAssignments.indexOfFirst { it.id == assignment.id }
        if (index < 0) storedAssignments += assignment else storedAssignments[index] = assignment
    }
    override suspend fun deleteAssignment(id: UUID) = lock.withLock {
        check(storedAssignments.removeAll { it.id == id }) { "Assignment not found." }
    }
}

interface StatusUpdateService {
    suspend fun list(target: StatusTarget): List<StatusUpdateEntry>
    suspend fun create(entry: StatusUpdateEntry)
    suspend fun update(entry: StatusUpdateEntry)
    suspend fun delete(id: UUID, target: StatusTarget)
}

@Singleton
class MockStatusUpdateService @Inject constructor() : StatusUpdateService {
    private val lock = Mutex()
    private val entries = mutableListOf<StatusUpdateEntry>()
    override suspend fun list(target: StatusTarget) = lock.withLock {
        DebugMockLatency.maybeDelay(160)
        entries.filter { it.target == target }.sortedByDescending { it.createdAt }
    }
    override suspend fun create(entry: StatusUpdateEntry) = lock.withLock {
        DebugMockLatency.maybeDelay(160); entries += entry
    }
    override suspend fun update(entry: StatusUpdateEntry) = lock.withLock {
        require(entry.source == StatusSource.MANUAL) { "AI-generated summaries cannot be edited manually." }
        val index = entries.indexOfFirst { it.id == entry.id }
        check(index >= 0) { "Status update not found." }
        entries[index] = entry
    }
    override suspend fun delete(id: UUID, target: StatusTarget) = lock.withLock {
        val entry = entries.firstOrNull { it.id == id && it.target == target } ?: error("Status update not found.")
        require(entry.source == StatusSource.MANUAL) { "AI-generated summaries cannot be edited manually." }
        entries.remove(entry)
        Unit
    }
}

interface NotifyService {
    suspend fun sentNotifications(scope: NotificationScope): List<SentNotificationRecord>
    suspend fun send(draft: NotificationDraft, scope: NotificationScope, senderName: String)
}

@Singleton
class MockNotifyService @Inject constructor() : NotifyService {
    private val lock = Mutex()
    private val records = mutableListOf<SentNotificationRecord>()
    override suspend fun sentNotifications(scope: NotificationScope) = lock.withLock {
        DebugMockLatency.maybeDelay(140); records.filter { it.scope == scope }.sortedByDescending { it.sentAt }
    }
    override suspend fun send(draft: NotificationDraft, scope: NotificationScope, senderName: String) = lock.withLock {
        DebugMockLatency.maybeDelay(300)
        require(draft.subject.isNotBlank() && draft.message.isNotBlank()) { "Enter a subject and message before sending." }
        records += SentNotificationRecord(scope = scope, subject = draft.subject.trim(), message = draft.message.trim(), to = draft.to, cc = draft.cc, senderName = senderName)
    }
}

object MockVenueCatalog {
    val hallId: UUID = uuid("A1000001-0000-4000-8000-000000000001")
    val prId: UUID = uuid("A1000002-0000-4000-8000-000000000002")
    val foodId: UUID = uuid("A1000003-0000-4000-8000-000000000003")
    val sponsorId: UUID = uuid("A1000004-0000-4000-8000-000000000004")
    private val now = System.currentTimeMillis()
    private fun venue(id: UUID, name: String, description: String, type: VenueType, message: String, items: Int) =
        Venue(id, name, description, type, VenueStatusUpdate(message, StatusCategory.INFO, now - 3_600_000), items, items / 2 + 2, items / 2 + 1)
    val venues = listOf(
        venue(hallId, "Main Auditorium", "Primary hall for keynotes and plenary sessions.", VenueType.HALL, "Final banner install in progress at the main entrance.", 3),
        venue(prId, "Media & Press Center", "Press briefings, interviews, and media operations.", VenueType.PR, "Press kit distribution underway.", 5),
        venue(foodId, "Food Court A", "Multi-cuisine stalls and beverage counters.", VenueType.FOOD, "Lunch service started.", 22),
        venue(sponsorId, "Platinum Lounge", "Exclusive sponsor meet-and-greet space.", VenueType.SPONSOR, "VIP check-in open.", 8),
    )
    val events = listOf(
        VenueEvent(uuid("E1000001-0000-4000-8000-000000000001"), hallId, "Opening Keynote", "Conference kickoff with keynote speakers.", now + 3_600_000, now + 10_800_000, 3, "Sound check complete"),
        VenueEvent(uuid("E1000002-0000-4000-8000-000000000002"), hallId, "Workshop Block A", "Parallel technical workshops.", now + 14_400_000, now + 21_600_000, 5, "Seating layout in progress"),
        VenueEvent(uuid("E1000003-0000-4000-8000-000000000003"), hallId, "Closing Ceremony", startTime = now + 86_400_000, endTime = now + 90_000_000, speakerCount = 2, statusSummary = "No status update yet"),
    )
}

interface VenueService {
    suspend fun fetchVenues(): List<Venue>
    suspend fun fetchUpcomingEvents(): List<HubEventItem>
    suspend fun fetchVenueDetail(id: UUID): VenueDetail
}
@Singleton
class MockVenueService @Inject constructor() : VenueService {
    override suspend fun fetchVenues() = DebugMockLatency.maybeDelay(600).let { MockVenueCatalog.venues }
    override suspend fun fetchUpcomingEvents() = DebugMockLatency.maybeDelay(500).let {
        MockVenueCatalog.events.map { event -> HubEventItem(event, MockVenueCatalog.venues.first { it.id == event.venueId }.name) }
    }
    override suspend fun fetchVenueDetail(id: UUID): VenueDetail {
        DebugMockLatency.maybeDelay(400)
        return VenueDetail(MockVenueCatalog.venues.first { it.id == id }, MockVenueCatalog.events.filter { it.venueId == id })
    }
}

interface EventService {
    suspend fun fetchEvents(): List<HubEventItem>
    suspend fun fetchEvent(id: UUID): HubEventItem
    suspend fun fetchEntries(eventId: UUID): List<EventEntry>
    suspend fun addAdHocEntry(eventId: UUID, draft: EventEntryDraft, enteredBy: String): EventEntry
    suspend fun removeEntry(id: UUID, eventId: UUID)
}
@Singleton
class MockEventService @Inject constructor() : EventService {
    private val lock = Mutex()
    private val entries = mutableMapOf<UUID, MutableList<EventEntry>>(
        MockVenueCatalog.events.first().id to mutableListOf(
            EventEntry(uuid("EE000003-0000-4000-8000-000000000003"), MockVenueCatalog.events.first().id, EntryKind.AD_HOC, "Sanjay Gupta", organization = "City Press", gateNote = "Walk-in press pass", enteredBy = "Gate desk"),
        ),
    )
    override suspend fun fetchEvents() = MockVenueService().fetchUpcomingEvents()
    override suspend fun fetchEvent(id: UUID) = fetchEvents().first { it.event.id == id }
    override suspend fun fetchEntries(eventId: UUID) = lock.withLock { entries[eventId].orEmpty().sortedByDescending { it.enteredAt } }
    override suspend fun addAdHocEntry(eventId: UUID, draft: EventEntryDraft, enteredBy: String) = lock.withLock {
        require(draft.attendeeName.isNotBlank())
        EventEntry(eventId = eventId, kind = EntryKind.AD_HOC, attendeeName = draft.attendeeName.trim(), email = draft.email.ifBlank { null }, organization = draft.organization.ifBlank { null }, gateNote = draft.gateNote.ifBlank { null }, enteredBy = enteredBy)
            .also { entries.getOrPut(eventId) { mutableListOf() } += it }
    }
    override suspend fun removeEntry(id: UUID, eventId: UUID) = lock.withLock {
        check(entries[eventId]?.removeAll { it.id == id } == true) { "Entry not found." }
    }
}

interface TransportService {
    suspend fun fetchTransportTasks(): List<CabTask>
    suspend fun fetchTransportTask(id: UUID): CabTask
    suspend fun submitCabRequest(draft: CabRequestDraft)
    suspend fun assignFleet(taskId: UUID, assignment: TransportFleetAssignment)
    suspend fun completeRequest(taskId: UUID)
    suspend fun cancelRequest(taskId: UUID, reason: String?)
}
@Singleton
class MockTransportService @Inject constructor() : TransportService {
    private val lock = Mutex()
    private val tasks = mutableListOf(
        CabTask(uuid("C1000001-0000-4000-8000-000000000001"), "Cab request — Meera S.", "VIP guest — placard at arrivals", PickupLocation.AIRPORT, System.currentTimeMillis() + 3_600_000),
        CabTask(uuid("C1000002-0000-4000-8000-000000000002"), "Cab request — Ravi K.", pickupLocation = PickupLocation.RAILWAY_STATION, expectedAt = System.currentTimeMillis() + 7_200_000, status = TransportRequestStatus.ALLOTTED, fleet = TransportFleetAssignment("TN 09 AB 1234", "Kumar", "+91 98765 43210", "Innova")),
        CabTask(uuid("C1000004-0000-4000-8000-000000000004"), "Cab request — Prof. Iyer", pickupLocation = PickupLocation.AIRPORT, expectedAt = System.currentTimeMillis() - 14_400_000, status = TransportRequestStatus.DONE),
    )
    override suspend fun fetchTransportTasks() = lock.withLock { DebugMockLatency.maybeDelay(400); tasks.toList() }
    override suspend fun fetchTransportTask(id: UUID) = lock.withLock { tasks.first { it.id == id } }
    override suspend fun submitCabRequest(draft: CabRequestDraft) = lock.withLock {
        tasks += CabTask(title = "Cab request — ${draft.guestName}", notes = draft.notes, pickupLocation = draft.pickupLocation, expectedAt = draft.expectedAt)
    }
    override suspend fun assignFleet(taskId: UUID, assignment: TransportFleetAssignment) = mutate(taskId) { it.copy(status = TransportRequestStatus.ALLOTTED, fleet = assignment) }
    override suspend fun completeRequest(taskId: UUID) = mutate(taskId) {
        require(it.status == TransportRequestStatus.ALLOTTED); it.copy(status = TransportRequestStatus.DONE)
    }
    override suspend fun cancelRequest(taskId: UUID, reason: String?) = mutate(taskId) {
        require(it.status == TransportRequestStatus.NEW || it.status == TransportRequestStatus.ALLOTTED)
        it.copy(status = TransportRequestStatus.CANCELLED, cancellationReason = reason)
    }
    private suspend fun mutate(id: UUID, block: (CabTask) -> CabTask) = lock.withLock {
        val index = tasks.indexOfFirst { it.id == id }; check(index >= 0); tasks[index] = block(tasks[index])
    }
}

interface AccommodationService {
    suspend fun fetchPools(): List<AccommodationPool>
    suspend fun fetchPool(id: UUID): AccommodationPool
    suspend fun fetchMyStatus(): SelfAccommodationStatus
}
@Singleton
class MockAccommodationService @Inject constructor() : AccommodationService {
    private val guest = AccommodationGuest(uuid("AC300001-0000-4000-8000-000000000001"), "Ananya Rao", "ananya@example.com", "+91 98765 10001")
    private val pools = listOf(
        AccommodationPool(uuid("AC100001-0000-4000-8000-000000000001"), "North Residency", "North campus · Gate 2", AccommodationPoolStatus.FILLING_FAST, "Two twin beds remain available", listOf(
            AccommodationRoom(uuid("AC200001-0000-4000-8000-000000000001"), "N-101", "Ground floor", AccommodationRoomType.TWIN, 2, "Near reception", listOf(RoomAllotment(guest = guest))),
            AccommodationRoom(uuid("AC200002-0000-4000-8000-000000000002"), "N-102", "Ground floor", AccommodationRoomType.TWIN, 2),
        )),
        AccommodationPool(uuid("AC100002-0000-4000-8000-000000000002"), "Garden Guest House", "East garden · Block C", AccommodationPoolStatus.READY, "All rooms inspected and ready", listOf(
            AccommodationRoom(uuid("AC200003-0000-4000-8000-000000000003"), "G-201", "First floor", AccommodationRoomType.SUITE, 2),
        )),
    )
    override suspend fun fetchPools() = DebugMockLatency.maybeDelay(180).let { pools }
    override suspend fun fetchPool(id: UUID) = fetchPools().first { it.id == id }
    override suspend fun fetchMyStatus() = SelfAccommodationStatus(SelfAccommodationState.ALLOTTED, "North Residency", "N-101")
}

interface FinanceService {
    suspend fun fetchProcurements(): List<FinanceProcurement>
    suspend fun fetchBills(): List<FinanceBill>
    suspend fun createBill(draft: BillDraft)
    suspend fun cancelBill(id: UUID)
}
@Singleton
class MockFinanceService @Inject constructor() : FinanceService {
    private val lock = Mutex()
    private val procurements = listOf(
        FinanceProcurement(uuid("FA000001-0000-4000-8000-000000000001"), "Main stage lighting", "Lighting rig and control desk for the closing ceremony.", "Production", "Grand Auditorium", "Ananya Rao", "Lotus Event Rentals", Money(18_750_000), FinanceWorkflowStatus.PENDING_APPROVAL),
        FinanceProcurement(uuid("FA000002-0000-4000-8000-000000000002"), "Volunteer catering", "Lunch and refreshments for 240 volunteers.", "Food", "Convention Centre", "Rahul Menon", "Saffron Kitchens", Money(8_420_000), FinanceWorkflowStatus.APPROVED),
        FinanceProcurement(uuid("FA000003-0000-4000-8000-000000000003"), "Directional signage", "Weatherproof wayfinding signs.", "Design", "All venues", "Meera Shah", "Northstar Prints", Money(3_680_000), FinanceWorkflowStatus.REJECTED),
    )
    private val bills = mutableListOf(
        FinanceBill(uuid("FB000001-0000-4000-8000-000000000001"), procurements[0].id, "INV-2026-041", "Lotus Event Rentals", Money(18_750_000), BillStatus.SUBMITTED, "Stage and lighting advance."),
        FinanceBill(uuid("FB000002-0000-4000-8000-000000000002"), procurements[1].id, "CAT-7782", "Saffron Kitchens", Money(8_420_000), BillStatus.PAID),
    )
    override suspend fun fetchProcurements() = DebugMockLatency.maybeDelay(180).let { procurements }
    override suspend fun fetchBills() = lock.withLock { DebugMockLatency.maybeDelay(180); bills.toList() }
    override suspend fun createBill(draft: BillDraft) = lock.withLock {
        require(draft.billNumber.isNotBlank()); bills += FinanceBill(procurementId = draft.procurementId, billNumber = draft.billNumber, vendorName = draft.vendorName, amount = draft.amount, status = draft.status, notes = draft.notes)
    }
    override suspend fun cancelBill(id: UUID) = lock.withLock {
        val index = bills.indexOfFirst { it.id == id }; check(index >= 0); bills[index] = bills[index].copy(status = BillStatus.CANCELLED)
    }
}

interface PosterService {
    suspend fun fetchPosters(): List<Poster>
    suspend fun fetchPoster(id: UUID): Poster
    suspend fun createPoster(draft: PosterDraft, requestedBy: String): Poster
}
@Singleton
class MockPosterService @Inject constructor() : PosterService {
    private val lock = Mutex()
    private val posters = mutableListOf(
        Poster(uuid("D1000001-0000-4000-8000-000000000001"), "Main entrance banner", "Welcome banner for the primary entrance.", PosterType.BANNER, PosterStatus.APPROVED, "Main Auditorium", "Meera S.", "Design Team"),
        Poster(uuid("D1000002-0000-4000-8000-000000000002"), "Stage backdrop", "Closing ceremony visual.", PosterType.FLEX, PosterStatus.IN_REVIEW, "Main Auditorium", "Ravi K.", "Anita Joseph"),
        Poster(uuid("D1000003-0000-4000-8000-000000000003"), "Press backdrop", "Media interview wall.", PosterType.FLEX, PosterStatus.DRAFT, "Media & Press Center", "Comms Team"),
    )
    override suspend fun fetchPosters() = lock.withLock { DebugMockLatency.maybeDelay(500); posters.toList() }
    override suspend fun fetchPoster(id: UUID) = lock.withLock { posters.first { it.id == id } }
    override suspend fun createPoster(draft: PosterDraft, requestedBy: String) = lock.withLock {
        require(draft.title.isNotBlank())
        Poster(UUID.randomUUID(), draft.title.trim(), draft.details, draft.posterType, PosterStatus.DRAFT, draft.venueName, requestedBy, draft.assignedDesigner).also { posters += it }
    }
}
