package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.EventDraft
import com.ashapps.convene.data.model.EventEntry
import com.ashapps.convene.data.model.EventEntryDraft
import com.ashapps.convene.data.model.EventSpeaker
import com.ashapps.convene.data.model.EventSpeakerDraft
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.RegisteredAttendee
import com.ashapps.convene.data.remote.CreateEventEntryRequest
import com.ashapps.convene.data.remote.CreateEventRegistrationRequest
import com.ashapps.convene.data.remote.CreateEventRequest
import com.ashapps.convene.data.remote.CreateSpeakerRequest
import com.ashapps.convene.data.remote.EventApi
import com.ashapps.convene.data.remote.PatchEventEntryRequest
import com.ashapps.convene.data.remote.PatchEventRequest
import com.ashapps.convene.data.remote.PatchSpeakerRequest
import com.ashapps.convene.data.remote.toApiInstant
import com.ashapps.convene.data.remote.toEventEntry
import com.ashapps.convene.data.remote.toEventSpeaker
import com.ashapps.convene.data.remote.toHubEventItem
import com.ashapps.convene.data.remote.toRegisteredAttendee
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpEventService @Inject constructor(
    private val eventApi: EventApi,
    private val api: ApiHandler,
) : EventService {

    override suspend fun fetchEvents(): List<HubEventItem> = api.runCatching {
        api.unwrap(eventApi.list()).events.map { it.toHubEventItem() }
    }

    override suspend fun fetchEvent(id: UUID): HubEventItem = api.runCatching {
        api.unwrap(eventApi.get(id.toString())).toHubEventItem()
    }

    override suspend fun createEvent(draft: EventDraft): HubEventItem = api.runCatching {
        require(draft.name.isNotBlank()) { "Name is required." }
        require(draft.endAt > draft.startAt) { "End must be after start." }
        api.unwrap(
            eventApi.create(
                CreateEventRequest(
                    venueId = draft.venueId.toString(),
                    name = draft.name.trim(),
                    description = draft.description.trim().ifBlank { null },
                    startAt = draft.startAt.toApiInstant(),
                    endAt = draft.endAt.toApiInstant(),
                ),
            ),
        ).toHubEventItem()
    }

    override suspend fun updateEvent(id: UUID, draft: EventDraft): HubEventItem = api.runCatching {
        require(draft.name.isNotBlank()) { "Name is required." }
        require(draft.endAt > draft.startAt) { "End must be after start." }
        api.unwrap(
            eventApi.update(
                id = id.toString(),
                body = PatchEventRequest(
                    venueId = draft.venueId.toString(),
                    name = draft.name.trim(),
                    description = draft.description.trim(),
                    startAt = draft.startAt.toApiInstant(),
                    endAt = draft.endAt.toApiInstant(),
                ),
            ),
        ).toHubEventItem()
    }

    override suspend fun deleteEvent(id: UUID) {
        api.runCatching {
            api.unwrap(eventApi.delete(id.toString()))
            Unit
        }
    }

    override suspend fun addSpeaker(eventId: UUID, draft: EventSpeakerDraft): EventSpeaker =
        api.runCatching {
            require(draft.name.isNotBlank()) { "Name is required." }
            require(draft.email.contains('@')) { "Valid email is required." }
            api.unwrap(
                eventApi.createSpeaker(
                    eventId = eventId.toString(),
                    body = CreateSpeakerRequest(
                        name = draft.name.trim(),
                        email = draft.email.trim().lowercase(),
                        title = draft.title.trim().ifBlank { null },
                    ),
                ),
            ).toEventSpeaker()
        }

    override suspend fun updateSpeaker(
        eventId: UUID,
        speakerId: UUID,
        draft: EventSpeakerDraft,
    ): EventSpeaker = api.runCatching {
        require(draft.name.isNotBlank()) { "Name is required." }
        require(draft.email.contains('@')) { "Valid email is required." }
        api.unwrap(
            eventApi.updateSpeaker(
                eventId = eventId.toString(),
                speakerId = speakerId.toString(),
                body = PatchSpeakerRequest(
                    name = draft.name.trim(),
                    email = draft.email.trim().lowercase(),
                    title = draft.title.trim().ifBlank { null },
                ),
            ),
        ).toEventSpeaker()
    }

    override suspend fun removeSpeaker(eventId: UUID, speakerId: UUID) {
        api.runCatching {
            api.unwrap(
                eventApi.deleteSpeaker(
                    eventId = eventId.toString(),
                    speakerId = speakerId.toString(),
                ),
            )
            Unit
        }
    }

    override suspend fun fetchEntries(eventId: UUID): List<EventEntry> = api.runCatching {
        api.unwrap(eventApi.listEntries(eventId.toString())).entries
            .map { it.toEventEntry() }
            .sortedByDescending { it.enteredAt }
    }

    override suspend fun createRegistration(
        eventId: UUID,
        name: String,
        email: String,
        organization: String?,
    ): RegisteredAttendee = api.runCatching {
        require(name.isNotBlank()) { "Name is required." }
        require(email.contains('@')) { "Valid email is required." }
        api.unwrap(
            eventApi.createRegistration(
                eventId = eventId.toString(),
                body = CreateEventRegistrationRequest(
                    name = name.trim(),
                    email = email.trim().lowercase(),
                    organization = organization?.trim()?.ifBlank { null },
                ),
            ),
        ).toRegisteredAttendee(eventId)
    }

    override suspend fun fetchRegisteredAttendees(eventId: UUID): List<RegisteredAttendee> =
        api.runCatching {
            api.unwrap(eventApi.listRegistrations(eventId.toString())).registrations
                .map { it.toRegisteredAttendee(eventId) }
        }

    override suspend fun addAdHocEntry(
        eventId: UUID,
        draft: EventEntryDraft,
        enteredBy: String,
    ): EventEntry = api.runCatching {
        require(draft.attendeeName.isNotBlank()) { "Attendee name is required." }
        val created = api.unwrap(
            eventApi.createEntries(
                eventId = eventId.toString(),
                body = CreateEventEntryRequest(
                    kind = "AD_HOC",
                    attendeeName = draft.attendeeName.trim(),
                    email = draft.email.trim().ifBlank { null },
                    organization = draft.organization.trim().ifBlank { null },
                    gateNote = draft.gateNote.trim().ifBlank { null },
                ),
            ),
        ).entries.first()
        created.toEventEntry()
    }

    override suspend fun addRegisteredEntries(
        eventId: UUID,
        attendeeIds: List<UUID>,
        gateNote: String?,
        enteredBy: String,
    ): List<EventEntry> = api.runCatching {
        require(attendeeIds.isNotEmpty()) { "Select at least one registrant." }
        api.unwrap(
            eventApi.createEntries(
                eventId = eventId.toString(),
                body = CreateEventEntryRequest(
                    kind = "REGISTERED",
                    registrationIds = attendeeIds.map { it.toString() },
                    gateNote = gateNote?.trim()?.ifBlank { null },
                ),
            ),
        ).entries.map { it.toEventEntry() }
    }

    override suspend fun updateEntry(
        id: UUID,
        eventId: UUID,
        draft: EventEntryDraft,
    ): EventEntry = api.runCatching {
        require(draft.attendeeName.isNotBlank()) { "Attendee name is required." }
        api.unwrap(
            eventApi.updateEntry(
                eventId = eventId.toString(),
                entryId = id.toString(),
                body = PatchEventEntryRequest(
                    attendeeName = draft.attendeeName.trim(),
                    email = draft.email.trim().ifBlank { null },
                    organization = draft.organization.trim().ifBlank { null },
                    gateNote = draft.gateNote.trim().ifBlank { null },
                ),
            ),
        ).toEventEntry()
    }

    override suspend fun removeEntry(id: UUID, eventId: UUID) {
        api.runCatching {
            api.unwrap(
                eventApi.deleteEntry(
                    eventId = eventId.toString(),
                    entryId = id.toString(),
                ),
            )
            Unit
        }
    }
}
