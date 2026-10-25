package com.ashapps.convene.data.model

import java.util.UUID

enum class StatusTargetType {
    VENUE, EVENT, TRANSPORT, PROCUREMENT, BILL, POSTER,
    ACCOMMODATION_POOL, ACCOMMODATION_ROOM, STAFF_ASSIGNMENT,
}

data class StatusTarget(val type: StatusTargetType, val id: UUID)

/** Mirrors backend statusupdate category. */
enum class StatusCategory {
    INFO, WARNING, BLOCKER, FINANCE, ACCOMMODATION, TRANSPORT,
}

enum class StatusSeverity { LOW, MEDIUM, HIGH, CRITICAL }

enum class StatusSource { MANUAL, AI_GENERATED }

data class StatusUpdateEntry(
    val id: UUID = UUID.randomUUID(),
    val target: StatusTarget,
    val message: String,
    val category: StatusCategory = StatusCategory.INFO,
    val severity: StatusSeverity = StatusSeverity.LOW,
    val source: StatusSource = StatusSource.MANUAL,
    val title: String? = null,
    val orgId: String? = null,
    val authorUserId: String? = null,
    val authorName: String? = null,
    val authorEmail: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
)
