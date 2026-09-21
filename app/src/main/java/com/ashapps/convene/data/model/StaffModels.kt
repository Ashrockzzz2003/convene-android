package com.ashapps.convene.data.model

import java.util.UUID

enum class StaffCategory { COLLEGE_STAFF, STUDENT, OTHER }
enum class Vertical { HALL, PR, FOOD, SPONSOR, TRANSPORT, ACCOMMODATION, FINANCE, DESIGN }
enum class StaffOrgRole { MEMBER, ADMIN }
enum class WorkStatus { UPCOMING, ONGOING, AT_RISK, COMPLETED }

/** One org membership with its own role (admin|member). */
data class StaffOrgMembership(
    val vertical: Vertical,
    val role: StaffOrgRole = StaffOrgRole.MEMBER,
)

data class StaffMember(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val email: String,
    val phone: String? = null,
    val category: StaffCategory,
    val memberships: List<StaffOrgMembership> = emptyList(),
    val isGeneralAdmin: Boolean = false,
) {
    val verticals: Set<Vertical>
        get() = memberships.map { it.vertical }.toSet()

    fun roleFor(vertical: Vertical): StaffOrgRole =
        memberships.firstOrNull { it.vertical == vertical }?.role ?: StaffOrgRole.MEMBER
}

/** Result of create/update; provisional password only when the API provisioned a new account. */
data class StaffSaveResult(
    val provisionalPassword: String? = null,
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
