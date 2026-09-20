package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiException
import com.ashapps.convene.api.ApiFailure
import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.StaffAssignment
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.remote.CreateStaffUserRequest
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.remote.PatchStaffUserRequest
import com.ashapps.convene.data.remote.StaffApi
import com.ashapps.convene.data.remote.toApiValue
import com.ashapps.convene.data.remote.toOrgSlug
import com.ashapps.convene.data.remote.toStaffMember
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpStaffService @Inject constructor(
    private val staffApi: StaffApi,
    private val api: ApiHandler,
) : StaffService {

    override suspend fun listMembers(
        query: String?,
        category: StaffCategory?,
        orgId: String?,
    ): List<StaffMember> = api.runCatching {
        val q = query?.trim()?.ifBlank { null }
        api.unwrap(staffApi.list(orgId = orgId, q = q)).users
            .map { it.toStaffMember() }
            .filter { category == null || it.category == category }
            .sortedBy { it.name.lowercase() }
    }

    override suspend fun saveMember(member: StaffMember) {
        api.runCatching {
            require(member.name.isNotBlank()) { "Name is required." }
            require(member.email.contains('@')) { "A valid email is required." }
            if (!member.isGeneralAdmin) {
                require(member.verticals.isNotEmpty()) { "Pick at least one org." }
            }
            val phone = member.phone?.trim()?.ifBlank { null }
            val orgIds = member.verticals.mapNotNull { vertical ->
                vertical.toOrgSlug()?.let { OrgCatalog.bySlug[it] }
            }.distinct()
            if (!member.isGeneralAdmin) {
                require(orgIds.isNotEmpty()) { "Pick at least one org." }
            }

            if (exists(member.id)) {
                val current = api.unwrap(staffApi.get(member.id.toString()))
                val currentOrgIds = current.orgs.map { it.orgId }.toSet()
                val desired = orgIds.toSet()
                val add = (desired - currentOrgIds).toList().ifEmpty { null }
                val remove = (currentOrgIds - desired).toList().ifEmpty { null }
                api.unwrap(
                    staffApi.update(
                        id = member.id.toString(),
                        body = PatchStaffUserRequest(
                            name = member.name.trim(),
                            phone = phone,
                            addOrgIds = add,
                            removeOrgIds = remove,
                        ),
                    ),
                )
            } else {
                api.unwrap(
                    staffApi.create(
                        CreateStaffUserRequest(
                            name = member.name.trim(),
                            email = member.email.trim(),
                            phone = phone,
                            orgIds = orgIds.ifEmpty { null },
                            orgRole = if (member.isGeneralAdmin) {
                                null
                            } else {
                                member.orgRole.toApiValue()
                            },
                            isGeneralAdmin = member.isGeneralAdmin,
                        ),
                    ),
                )
            }
            Unit
        }
    }

    override suspend fun deleteMember(id: UUID) {
        api.runCatching {
            api.unwrap(staffApi.delete(id.toString()))
            Unit
        }
    }

    override suspend fun assignments(target: StatusTarget): List<StaffAssignment> = emptyList()

    override suspend fun saveAssignment(assignment: StaffAssignment) {
        error("Use StaffAllotmentService for venue staff tasks.")
    }

    override suspend fun deleteAssignment(id: UUID) {
        error("Use StaffAllotmentService for venue staff tasks.")
    }

    private suspend fun exists(id: UUID): Boolean = try {
        api.unwrap(staffApi.get(id.toString()))
        true
    } catch (e: ApiException) {
        if (e.failure is ApiFailure.NotFound) false else throw e
    }
}
