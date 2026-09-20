package com.ashapps.convene.data.model

import java.util.UUID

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
