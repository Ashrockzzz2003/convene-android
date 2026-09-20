package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.EventEntry
import com.ashapps.convene.data.model.EventEntryDraft
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.RegisteredAttendee
import com.ashapps.convene.data.remote.CreateEventEntryRequest
import com.ashapps.convene.data.remote.EventApi
import com.ashapps.convene.data.remote.PatchEventEntryRequest
import com.ashapps.convene.data.remote.toEventEntry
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

    override suspend fun fetchEntries(eventId: UUID): List<EventEntry> = api.runCatching {
        api.unwrap(eventApi.listEntries(eventId.toString())).entries
            .map { it.toEventEntry() }
            .sortedByDescending { it.enteredAt }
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
