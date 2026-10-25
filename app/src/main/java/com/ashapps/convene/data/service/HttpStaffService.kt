package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiException
import com.ashapps.convene.api.ApiFailure
import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.StaffAssignment
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.model.StaffOrgMembership
import com.ashapps.convene.data.model.StaffOrgRole
import com.ashapps.convene.data.model.StaffSaveResult
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.remote.CreateStaffUserRequest
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.remote.PatchStaffUserRequest
import com.ashapps.convene.data.remote.StaffApi
import com.ashapps.convene.data.remote.toApiValue
import com.ashapps.convene.data.remote.toOrgSlug
import com.ashapps.convene.data.remote.toStaffMember
import com.ashapps.convene.data.remote.toStaffOrgRoleOrNull
import com.ashapps.convene.data.remote.toVerticalOrNull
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

    override suspend fun getMember(id: UUID): StaffMember = api.runCatching {
        api.unwrap(staffApi.get(id.toString())).toStaffMember()
    }

    override suspend fun saveMember(member: StaffMember): StaffSaveResult = api.runCatching {
        require(member.name.isNotBlank()) { "Name is required." }
        require(member.email.contains('@')) { "A valid email is required." }
        val memberships = member.memberships.distinctBy { it.vertical }
        if (!member.isGeneralAdmin) {
            require(memberships.isNotEmpty()) { "Pick at least one org." }
        }
        val phone = member.phone?.trim()?.ifBlank { null }
        val email = member.email.trim().lowercase()
        val name = member.name.trim()
        val type = member.category.name
        val conferenceRole = member.conferenceRole?.name
        val affiliation = member.affiliation?.trim()?.ifBlank { null }

        if (exists(member.id)) {
            updateExisting(
                id = member.id.toString(),
                name = name,
                phone = phone,
                email = email,
                type = type,
                conferenceRole = conferenceRole,
                affiliation = affiliation,
                desired = memberships,
            )
            StaffSaveResult()
        } else {
            createNew(
                name = name,
                email = email,
                phone = phone,
                type = type,
                conferenceRole = conferenceRole,
                affiliation = affiliation,
                demoPassword = member.demoPassword,
                isGeneralAdmin = member.isGeneralAdmin,
                memberships = memberships,
            )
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

    private suspend fun createNew(
        name: String,
        email: String,
        phone: String?,
        type: String,
        conferenceRole: String?,
        affiliation: String?,
        demoPassword: Boolean,
        isGeneralAdmin: Boolean,
        memberships: List<StaffOrgMembership>,
    ): StaffSaveResult {
        if (isGeneralAdmin && memberships.isEmpty()) {
            val created = api.unwrap(
                staffApi.create(
                    CreateStaffUserRequest(
                        name = name,
                        email = email,
                        phone = phone,
                        type = type,
                        conferenceRole = conferenceRole,
                        affiliation = affiliation,
                        orgIds = null,
                        orgRole = null,
                        isGeneralAdmin = true,
                        demoPassword = demoPassword,
                    ),
                ),
            )
            return StaffSaveResult(provisionalPassword = created.provisionalPassword)
        }

        // API applies one org_role per create — group by role so mixed memberships work.
        var provisional: String? = null
        var first = true
        for ((role, group) in memberships.groupBy { it.role }) {
            val orgIds = group.mapNotNull { it.vertical.toOrgId() }
            require(orgIds.isNotEmpty()) { "Pick at least one org." }
            val created = api.unwrap(
                staffApi.create(
                    CreateStaffUserRequest(
                        name = name,
                        email = email,
                        phone = phone,
                        type = type,
                        conferenceRole = conferenceRole,
                        affiliation = affiliation,
                        orgIds = orgIds,
                        orgRole = role.toApiValue(),
                        isGeneralAdmin = isGeneralAdmin && first,
                        demoPassword = demoPassword,
                    ),
                ),
            )
            if (provisional == null) provisional = created.provisionalPassword
            first = false
        }
        return StaffSaveResult(provisionalPassword = provisional)
    }

    private suspend fun updateExisting(
        id: String,
        name: String,
        phone: String?,
        email: String,
        type: String,
        conferenceRole: String?,
        affiliation: String?,
        desired: List<StaffOrgMembership>,
    ) {
        val current = api.unwrap(staffApi.get(id))
        val currentByVertical = current.orgs.mapNotNull { org ->
            val vertical = org.orgSlug.toVerticalOrNull() ?: return@mapNotNull null
            vertical to (org.role.toStaffOrgRoleOrNull() ?: StaffOrgRole.MEMBER)
        }.toMap()
        val desiredByVertical = desired.associate { it.vertical to it.role }

        val removeVerticals = currentByVertical.keys - desiredByVertical.keys
        // Role changes require detach + re-attach with the new org_role.
        val roleChanged = desiredByVertical.filter { (vertical, role) ->
            currentByVertical[vertical] != null && currentByVertical[vertical] != role
        }.keys
        val removeOrgIds = (removeVerticals + roleChanged).mapNotNull { it.toOrgId() }

        api.unwrap(
            staffApi.update(
                id = id,
                body = PatchStaffUserRequest(
                    name = name,
                    phone = phone,
                    type = type,
                    conferenceRole = conferenceRole,
                    affiliation = affiliation,
                    addOrgIds = null,
                    removeOrgIds = removeOrgIds.ifEmpty { null },
                ),
            ),
        )

        val toAttach = desired.filter { membership ->
            val existing = currentByVertical[membership.vertical]
            existing == null || existing != membership.role
        }
        for ((role, group) in toAttach.groupBy { it.role }) {
            val orgIds = group.mapNotNull { it.vertical.toOrgId() }
            if (orgIds.isEmpty()) continue
            api.unwrap(
                staffApi.create(
                    CreateStaffUserRequest(
                        name = name,
                        email = email,
                        phone = phone,
                        type = type,
                        conferenceRole = conferenceRole,
                        affiliation = affiliation,
                        orgIds = orgIds,
                        orgRole = role.toApiValue(),
                        isGeneralAdmin = false,
                    ),
                ),
            )
        }
    }

    private fun Vertical.toOrgId(): String? =
        toOrgSlug()?.let { OrgCatalog.bySlug[it] }

    private suspend fun exists(id: UUID): Boolean = try {
        api.unwrap(staffApi.get(id.toString()))
        true
    } catch (e: ApiException) {
        if (e.failure is ApiFailure.NotFound) false else throw e
    }
}
