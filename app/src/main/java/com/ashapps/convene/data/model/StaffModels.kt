package com.ashapps.convene.data.model

import java.util.UUID

enum class StaffCategory { COLLEGE_STAFF, STUDENT, OTHER }
enum class Vertical { HALL, PR, FOOD, SPONSOR, TRANSPORT, ACCOMMODATION, FINANCE }
enum class WorkStatus { UPCOMING, ONGOING, AT_RISK, COMPLETED }
data class StaffMember(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val email: String,
    val phone: String? = null,
    val category: StaffCategory,
    val verticals: Set<Vertical> = emptySet(),
)
data class StaffAssignment(
    val id: UUID = UUID.randomUUID(),
    val staffId: UUID,
    val target: StatusTarget,
    val role: String,
    val status: WorkStatus = WorkStatus.UPCOMING,
)
