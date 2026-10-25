package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.StaffAllotment
import com.ashapps.convene.data.model.StaffAllotmentCreate
import com.ashapps.convene.data.model.StaffAllotmentPatch
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.WorkStatus
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface StaffAllotmentService {
    suspend fun listForVenue(venueId: UUID): List<StaffAllotment>
    suspend fun listForTarget(targetType: String, targetId: UUID): List<StaffAllotment>
    suspend fun listMine(): List<StaffAllotment>
    suspend fun get(id: UUID): StaffAllotment
    suspend fun listForOrg(orgId: String): List<StaffAllotment>
    /** Always inserts a new task (multiple per target allowed). */
    suspend fun create(request: StaffAllotmentCreate): StaffAllotment
    suspend fun update(id: UUID, patch: StaffAllotmentPatch): StaffAllotment
    suspend fun delete(id: UUID)
    /** MVP assignee picker — no staff directory API yet. */
    suspend fun assignableMembers(orgId: String): List<StaffMember>
}

@Singleton
class MockStaffAllotmentService @Inject constructor() : StaffAllotmentService {
    private val lock = Mutex()
    private val members = mutableListOf(
        StaffMember(
            uuid("51100001-0000-4000-8000-000000000001"),
            "Meera S.",
            "meera@amrita.edu",
            "+91 90000 00001",
            StaffCategory.FACULTY,
        ),
        StaffMember(
            uuid("51100002-0000-4000-8000-000000000002"),
            "Ravi K.",
            "ravi@student.amrita.edu",
            "+91 90000 00002",
            StaffCategory.STUDENT,
        ),
        StaffMember(
            uuid("51100003-0000-4000-8000-000000000003"),
            "Anita Joseph",
            "anita@vendor.example",
            null,
            StaffCategory.OTHER,
        ),
    )
    private val allotments = mutableListOf(
        StaffAllotment(
            id = uuid("51200001-0000-4000-8000-000000000001"),
            orgId = "0198c2d1-0000-7000-8000-000000000001",
            orgMemberId = "mock-member-1",
            targetType = "venue",
            targetId = MockVenueCatalog.hallId,
            venueId = MockVenueCatalog.hallId,
            title = "Venue lead",
            description = "Opens main doors",
            status = WorkStatus.ONGOING,
            userId = members[0].id.toString(),
        ),
        StaffAllotment(
            id = uuid("51200002-0000-4000-8000-000000000002"),
            orgId = "0198c2d1-0000-7000-8000-000000000001",
            orgMemberId = "mock-member-2",
            targetType = "venue",
            targetId = MockVenueCatalog.hallId,
            venueId = MockVenueCatalog.hallId,
            title = "Stage crew",
            status = WorkStatus.UPCOMING,
            userId = members[1].id.toString(),
        ),
    )

    override suspend fun listForVenue(venueId: UUID): List<StaffAllotment> =
        listForTarget("venue", venueId)

    override suspend fun listForTarget(targetType: String, targetId: UUID): List<StaffAllotment> =
        lock.withLock {
            DebugMockLatency.maybeDelay(180)
            allotments.filter { it.targetType == targetType && it.targetId == targetId }
        }

    override suspend fun listMine(): List<StaffAllotment> = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        allotments.toList()
    }

    override suspend fun get(id: UUID): StaffAllotment = lock.withLock {
        DebugMockLatency.maybeDelay(120)
        allotments.first { it.id == id }
    }

    override suspend fun listForOrg(orgId: String): List<StaffAllotment> = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        allotments.filter { it.orgId == orgId }
    }

    override suspend fun create(request: StaffAllotmentCreate): StaffAllotment = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        require(request.title.isNotBlank()) { "title is required" }
        val row = StaffAllotment(
            id = UUID.randomUUID(),
            orgId = request.orgId,
            orgMemberId = "mock-${request.userId}",
            targetType = request.targetType,
            targetId = request.targetId,
            venueId = if (request.targetType == "venue") request.targetId else null,
            title = request.title.trim(),
            description = request.description?.trim()?.ifBlank { null },
            status = request.status,
            userId = request.userId,
        )
        allotments += row
        row
    }

    override suspend fun update(id: UUID, patch: StaffAllotmentPatch): StaffAllotment = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        val index = allotments.indexOfFirst { it.id == id }
        check(index >= 0) { "Allotment not found." }
        val current = allotments[index]
        val nextTitle = patch.title?.trim()
        require(nextTitle == null || nextTitle.isNotEmpty()) { "title must be non-empty" }
        val updated = current.copy(
            userId = patch.userId ?: current.userId,
            title = nextTitle ?: current.title,
            description = patch.description ?: current.description,
            status = patch.status ?: current.status,
            orgMemberId = patch.userId?.let { "mock-$it" } ?: current.orgMemberId,
        )
        allotments[index] = updated
        updated
    }

    override suspend fun delete(id: UUID) = lock.withLock {
        DebugMockLatency.maybeDelay(180)
        check(allotments.removeAll { it.id == id }) { "Allotment not found." }
    }

    override suspend fun assignableMembers(orgId: String): List<StaffMember> = lock.withLock {
        members.toList()
    }
}
