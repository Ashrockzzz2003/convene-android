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
