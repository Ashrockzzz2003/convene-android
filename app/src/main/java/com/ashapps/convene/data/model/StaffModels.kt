package com.ashapps.convene.data.model

import java.util.UUID

enum class StaffCategory { COLLEGE_STAFF, STUDENT, OTHER }
enum class Vertical { HALL, PR, FOOD, SPONSOR, TRANSPORT, ACCOMMODATION, FINANCE, DESIGN }
enum class StaffOrgRole { MEMBER, ADMIN }
enum class WorkStatus { UPCOMING, ONGOING, AT_RISK, COMPLETED }

data class StaffMember(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val email: String,
    val phone: String? = null,
    val category: StaffCategory,
    val verticals: Set<Vertical> = emptySet(),
    val isGeneralAdmin: Boolean = false,
    /** Org role applied on create (`admin`|`member`). From API when listing. */
    val orgRole: StaffOrgRole = StaffOrgRole.MEMBER,
)

data class StaffAssignment(
    val id: UUID = UUID.randomUUID(),
    val staffId: UUID,
    val target: StatusTarget,
    val role: String,
    val notes: String? = null,
    val status: WorkStatus = WorkStatus.UPCOMING,
)

/** API staff allotment task on a target. Many per entity. */
data class StaffAllotment(
    val id: UUID,
    val orgId: String,
    val orgMemberId: String,
    val targetType: String,
    val targetId: UUID,
    val venueId: UUID? = null,
    val title: String,
    val description: String? = null,
    val status: WorkStatus = WorkStatus.UPCOMING,
    /** Known when created/patched with user_id; list responses may omit. */
    val userId: String? = null,
)

data class StaffAllotmentCreate(
    val orgId: String,
    val targetType: String = "venue",
    val targetId: UUID,
    val userId: String,
    val title: String,
    val description: String? = null,
    val status: WorkStatus = WorkStatus.UPCOMING,
)

data class StaffAllotmentPatch(
    val userId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val status: WorkStatus? = null,
)
