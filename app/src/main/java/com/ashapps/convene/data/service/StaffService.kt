package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import com.ashapps.convene.data.remote.toVerticalOrNull
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface StaffService {
    suspend fun listMembers(
        query: String? = null,
        category: StaffCategory? = null,
        orgId: String? = null,
    ): List<StaffMember>
    suspend fun getMember(id: UUID): StaffMember
    suspend fun saveMember(member: StaffMember): StaffSaveResult
    suspend fun deleteMember(id: UUID)
    suspend fun assignments(target: StatusTarget): List<StaffAssignment>
    suspend fun saveAssignment(assignment: StaffAssignment)
    suspend fun deleteAssignment(id: UUID)
}

@Singleton
class MockStaffService @Inject constructor() : StaffService {
    private val lock = Mutex()
    private val members = mutableListOf(
        StaffMember(
            uuid("51100001-0000-4000-8000-000000000001"),
            "Meera S.",
            "meera@amrita.edu",
            "+91 90000 00001",
            StaffCategory.FACULTY,
            memberships = listOf(
                StaffOrgMembership(Vertical.HALL, StaffOrgRole.ADMIN),
                StaffOrgMembership(Vertical.PR, StaffOrgRole.MEMBER),
            ),
        ),
        StaffMember(
            uuid("51100002-0000-4000-8000-000000000002"),
            "Ravi K.",
            "ravi@student.amrita.edu",
            "+91 90000 00002",
            StaffCategory.STUDENT,
            memberships = listOf(
                StaffOrgMembership(Vertical.HALL),
                StaffOrgMembership(Vertical.TRANSPORT),
            ),
        ),
        StaffMember(
            uuid("51100003-0000-4000-8000-000000000003"),
            "Anita Joseph",
            "anita@vendor.example",
            null,
            StaffCategory.OTHER,
            memberships = listOf(StaffOrgMembership(Vertical.FOOD)),
        ),
    )
    private val storedAssignments = mutableListOf(
        StaffAssignment(
            uuid("51200001-0000-4000-8000-000000000001"),
            members[0].id,
            StatusTarget(StatusTargetType.VENUE, MockVenueCatalog.hallId),
            "Venue lead",
            status = WorkStatus.ONGOING,
        ),
        StaffAssignment(
            uuid("51200002-0000-4000-8000-000000000002"),
            members[1].id,
            StatusTarget(StatusTargetType.VENUE, MockVenueCatalog.hallId),
            "Stage crew",
        ),
    )

    override suspend fun listMembers(query: String?, category: StaffCategory?, orgId: String?) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val q = query.orEmpty().trim()
        val orgVertical = orgId
            ?.let { com.ashapps.convene.data.remote.OrgCatalog.byOrgId[it] }
            ?.apiValue
            ?.let { slug -> slug.toVerticalOrNull() }
        members.filter { category == null || it.category == category }
            .filter { orgVertical == null || orgVertical in it.verticals }
            .filter { q.isBlank() || it.name.contains(q, true) || it.email.contains(q, true) }
            .sortedBy { it.name.lowercase() }
    }

    override suspend fun getMember(id: UUID): StaffMember = lock.withLock {
        DebugMockLatency.maybeDelay(120)
        members.first { it.id == id }
    }

    override suspend fun saveMember(member: StaffMember): StaffSaveResult = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        require(members.none { it.id != member.id && it.email.equals(member.email, true) }) { "A staff member with this email already exists." }
        val index = members.indexOfFirst { it.id == member.id }
        val isCreate = index < 0
        if (isCreate) members += member else members[index] = member
        StaffSaveResult(provisionalPassword = if (isCreate) "mock-staff-pass" else null)
    }
    override suspend fun deleteMember(id: UUID) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        check(members.removeAll { it.id == id }) { "That staff record could not be found." }
        storedAssignments.removeAll { it.staffId == id }
        Unit
    }
    override suspend fun assignments(target: StatusTarget) = lock.withLock { storedAssignments.filter { it.target == target } }
    override suspend fun saveAssignment(assignment: StaffAssignment) = lock.withLock {
        require(members.any { it.id == assignment.staffId })
        val index = storedAssignments.indexOfFirst { it.id == assignment.id }
        if (index < 0) storedAssignments += assignment else storedAssignments[index] = assignment
    }
    override suspend fun deleteAssignment(id: UUID) = lock.withLock {
        check(storedAssignments.removeAll { it.id == id }) { "Assignment not found." }
    }
}
