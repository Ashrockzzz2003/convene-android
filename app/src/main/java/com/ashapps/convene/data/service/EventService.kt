package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface EventService {
    suspend fun fetchEvents(): List<HubEventItem>
    suspend fun fetchEvent(id: UUID): HubEventItem
    suspend fun createEvent(draft: EventDraft): HubEventItem
    suspend fun updateEvent(id: UUID, draft: EventDraft): HubEventItem
    suspend fun deleteEvent(id: UUID)
    suspend fun addSpeaker(eventId: UUID, draft: EventSpeakerDraft): EventSpeaker
    suspend fun updateSpeaker(eventId: UUID, speakerId: UUID, draft: EventSpeakerDraft): EventSpeaker
    suspend fun removeSpeaker(eventId: UUID, speakerId: UUID)
    suspend fun fetchEntries(eventId: UUID): List<EventEntry>
    suspend fun fetchRegisteredAttendees(eventId: UUID): List<RegisteredAttendee>
    suspend fun createRegistration(eventId: UUID, name: String, email: String, organization: String?): RegisteredAttendee
    suspend fun addAdHocEntry(eventId: UUID, draft: EventEntryDraft, enteredBy: String): EventEntry
    suspend fun addRegisteredEntries(eventId: UUID, attendeeIds: List<UUID>, gateNote: String?, enteredBy: String): List<EventEntry>
    suspend fun updateEntry(id: UUID, eventId: UUID, draft: EventEntryDraft): EventEntry
    suspend fun removeEntry(id: UUID, eventId: UUID)
}
@Singleton
class MockEventService @Inject constructor() : EventService {
    private val lock = Mutex()
    private val keynoteId = MockVenueCatalog.events.first().id
    private val roster = mutableMapOf(
        keynoteId to mutableListOf(
            RegisteredAttendee(uuid("B1000001-0000-4000-8000-000000000001"), keynoteId, "Priya Nair", "priya@example.com", "Amrita"),
            RegisteredAttendee(uuid("B1000002-0000-4000-8000-000000000002"), keynoteId, "Arjun Das", "arjun@example.com", "Sponsor desk"),
            RegisteredAttendee(uuid("B1000003-0000-4000-8000-000000000003"), keynoteId, "Neha Iyer", "neha@example.com", "IEEE"),
            RegisteredAttendee(uuid("B1000004-0000-4000-8000-000000000004"), keynoteId, "Vikram Shah", "vikram@example.com", "Alumni"),
        ),
    )
    private val entries = mutableMapOf<UUID, MutableList<EventEntry>>(
        keynoteId to mutableListOf(
            EventEntry(uuid("EE000001-0000-4000-8000-000000000001"), keynoteId, EntryKind.REGISTERED, uuid("B1000001-0000-4000-8000-000000000001"), "Priya Nair", email = "priya@example.com", organization = "Amrita", enteredBy = "Registration"),
            EventEntry(uuid("EE000002-0000-4000-8000-000000000002"), keynoteId, EntryKind.REGISTERED, uuid("B1000002-0000-4000-8000-000000000002"), "Arjun Das", organization = "Sponsor desk", enteredBy = "Registration"),
            EventEntry(uuid("EE000003-0000-4000-8000-000000000003"), keynoteId, EntryKind.AD_HOC, attendeeName = "Sanjay Gupta", organization = "City Press", gateNote = "Walk-in press pass", enteredBy = "Gate desk"),
        ),
    )
    override suspend fun fetchEvents() = MockVenueService().fetchUpcomingEvents()
    override suspend fun fetchEvent(id: UUID) = fetchEvents().first { it.event.id == id }
    override suspend fun createEvent(draft: EventDraft): HubEventItem = lock.withLock {
        require(draft.name.isNotBlank()) { "Name is required." }
        require(draft.endAt > draft.startAt) { "End must be after start." }
        val venue = MockVenueCatalog.venues.firstOrNull { it.id == draft.venueId }
            ?: error("Venue not found.")
        val event = VenueEvent(
            id = UUID.randomUUID(),
            venueId = draft.venueId,
            name = draft.name.trim(),
            description = draft.description.trim(),
            startTime = draft.startAt,
            endTime = draft.endAt,
            speakerCount = 0,
            statusSummary = "Scheduled",
        )
        MockVenueCatalog.events += event
        HubEventItem(event, venue.name)
    }

    override suspend fun updateEvent(id: UUID, draft: EventDraft): HubEventItem = lock.withLock {
        require(draft.name.isNotBlank()) { "Name is required." }
        require(draft.endAt > draft.startAt) { "End must be after start." }
        val index = MockVenueCatalog.events.indexOfFirst { it.id == id }.also { check(it >= 0) }
        val venue = MockVenueCatalog.venues.firstOrNull { it.id == draft.venueId }
            ?: error("Venue not found.")
        val existing = MockVenueCatalog.events[index]
        val updated = existing.copy(
            venueId = draft.venueId,
            name = draft.name.trim(),
            description = draft.description.trim(),
            startTime = draft.startAt,
            endTime = draft.endAt,
        )
        MockVenueCatalog.events[index] = updated
        HubEventItem(updated, venue.name)
    }

    override suspend fun deleteEvent(id: UUID) = lock.withLock {
        check(MockVenueCatalog.events.removeAll { it.id == id }) { "Event not found." }
        entries.remove(id)
        roster.remove(id)
        Unit
    }

    override suspend fun addSpeaker(eventId: UUID, draft: EventSpeakerDraft): EventSpeaker = lock.withLock {
        require(draft.name.isNotBlank()) { "Name is required." }
        require(draft.email.contains('@')) { "Valid email is required." }
        val index = MockVenueCatalog.events.indexOfFirst { it.id == eventId }.also { check(it >= 0) }
        val event = MockVenueCatalog.events[index]
        val speaker = EventSpeaker(
            id = UUID.randomUUID(),
            name = draft.name.trim(),
            email = draft.email.trim().lowercase(),
            title = draft.title.trim().ifBlank { null },
        )
        val speakers = event.speakers + speaker
        MockVenueCatalog.events[index] = event.copy(speakers = speakers, speakerCount = speakers.size)
        speaker
    }

    override suspend fun updateSpeaker(
        eventId: UUID,
        speakerId: UUID,
        draft: EventSpeakerDraft,
    ): EventSpeaker = lock.withLock {
        require(draft.name.isNotBlank()) { "Name is required." }
        require(draft.email.contains('@')) { "Valid email is required." }
        val eventIndex = MockVenueCatalog.events.indexOfFirst { it.id == eventId }.also { check(it >= 0) }
        val event = MockVenueCatalog.events[eventIndex]
        val speakerIndex = event.speakers.indexOfFirst { it.id == speakerId }.also { check(it >= 0) }
        val updated = event.speakers[speakerIndex].copy(
            name = draft.name.trim(),
            email = draft.email.trim().lowercase(),
            title = draft.title.trim().ifBlank { null },
        )
        val speakers = event.speakers.toMutableList().also { it[speakerIndex] = updated }
        MockVenueCatalog.events[eventIndex] = event.copy(speakers = speakers, speakerCount = speakers.size)
        updated
    }

    override suspend fun removeSpeaker(eventId: UUID, speakerId: UUID) = lock.withLock {
        val eventIndex = MockVenueCatalog.events.indexOfFirst { it.id == eventId }.also { check(it >= 0) }
        val event = MockVenueCatalog.events[eventIndex]
        val speakers = event.speakers.filterNot { it.id == speakerId }
        check(speakers.size < event.speakers.size) { "Speaker not found." }
        MockVenueCatalog.events[eventIndex] = event.copy(speakers = speakers, speakerCount = speakers.size)
        Unit
    }

    override suspend fun fetchEntries(eventId: UUID) = lock.withLock { entries[eventId].orEmpty().sortedByDescending { it.enteredAt } }
    override suspend fun createRegistration(
        eventId: UUID,
        name: String,
        email: String,
        organization: String?,
    ): RegisteredAttendee = lock.withLock {
        require(name.isNotBlank()) { "Name is required." }
        require(email.contains('@')) { "Valid email is required." }
        val attendee = RegisteredAttendee(
            eventId = eventId,
            name = name.trim(),
            email = email.trim().lowercase(),
            organization = organization?.trim()?.ifBlank { null },
        )
        roster.getOrPut(eventId) { mutableListOf() } += attendee
        attendee
    }

    override suspend fun fetchRegisteredAttendees(eventId: UUID) = lock.withLock {
        roster.getOrPut(eventId) {
            mutableListOf(
                RegisteredAttendee(eventId = eventId, name = "Guest One", email = "guest1@example.com", organization = "Walk-up"),
                RegisteredAttendee(eventId = eventId, name = "Guest Two", email = "guest2@example.com"),
            )
        }.toList()
    }
    override suspend fun addAdHocEntry(eventId: UUID, draft: EventEntryDraft, enteredBy: String) = lock.withLock {
        require(draft.attendeeName.isNotBlank())
        EventEntry(eventId = eventId, kind = EntryKind.AD_HOC, attendeeName = draft.attendeeName.trim(), email = draft.email.ifBlank { null }, organization = draft.organization.ifBlank { null }, gateNote = draft.gateNote.ifBlank { null }, enteredBy = enteredBy)
            .also { entries.getOrPut(eventId) { mutableListOf() } += it }
    }
    override suspend fun addRegisteredEntries(eventId: UUID, attendeeIds: List<UUID>, gateNote: String?, enteredBy: String) = lock.withLock {
        val list = roster[eventId].orEmpty()
        val existing = entries.getOrPut(eventId) { mutableListOf() }
        val added = attendeeIds.map { attendeeId ->
            val attendee = list.firstOrNull { it.id == attendeeId } ?: error("Attendee not found.")
            check(existing.none { it.registeredAttendeeId == attendeeId }) { "${attendee.name} already checked in." }
            EventEntry(
                eventId = eventId,
                kind = EntryKind.REGISTERED,
                registeredAttendeeId = attendee.id,
                attendeeName = attendee.name,
                email = attendee.email,
                organization = attendee.organization,
                gateNote = gateNote?.ifBlank { null },
                enteredBy = enteredBy,
            )
        }
        existing += added
        added
    }
    override suspend fun updateEntry(id: UUID, eventId: UUID, draft: EventEntryDraft) = lock.withLock {
        require(draft.attendeeName.isNotBlank())
        val list = entries[eventId] ?: error("Entry not found.")
        val index = list.indexOfFirst { it.id == id }.also { check(it >= 0) }
        list[index] = list[index].copy(
            attendeeName = draft.attendeeName.trim(),
            email = draft.email.ifBlank { null },
            organization = draft.organization.ifBlank { null },
            gateNote = draft.gateNote.ifBlank { null },
            updatedAt = System.currentTimeMillis(),
        )
        list[index]
    }
    override suspend fun removeEntry(id: UUID, eventId: UUID) = lock.withLock {
        check(entries[eventId]?.removeAll { it.id == id } == true) { "Entry not found." }
    }
}
