package com.ashapps.convene.data.model

import java.util.UUID

enum class EntryKind { REGISTERED, AD_HOC }
data class RegisteredAttendee(
    val id: UUID = UUID.randomUUID(),
    val eventId: UUID,
    val name: String,
    val email: String,
    val organization: String? = null,
)
data class EventEntry(
    val id: UUID = UUID.randomUUID(),
    val eventId: UUID,
    val kind: EntryKind,
    val registeredAttendeeId: UUID? = null,
    val attendeeName: String,
    val email: String? = null,
    val organization: String? = null,
    val gateNote: String? = null,
    val enteredBy: String,
    val enteredAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = enteredAt,
)
data class EventEntryDraft(
    val attendeeName: String,
    val email: String = "",
    val organization: String = "",
    val gateNote: String = "",
)
