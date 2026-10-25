package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiException
import com.ashapps.convene.api.ApiFailure
import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.StaffAllotment
import com.ashapps.convene.data.model.StaffAllotmentCreate
import com.ashapps.convene.data.model.StaffAllotmentPatch
import com.ashapps.convene.data.model.StaffMember
import com.ashapps.convene.data.remote.CreateStaffAllotmentRequest
import com.ashapps.convene.data.remote.PatchStaffAllotmentRequest
import com.ashapps.convene.data.remote.StaffAllotmentApi
import com.ashapps.convene.data.remote.StaffApi
import com.ashapps.convene.data.remote.toApiValue
import com.ashapps.convene.data.remote.toStaffAllotment
import com.ashapps.convene.data.remote.toStaffMember
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpStaffAllotmentService @Inject constructor(
    private val api: StaffAllotmentApi,
    private val staffApi: StaffApi,
    private val handler: ApiHandler,
) : StaffAllotmentService {

    /** List responses omit user_id — remember from create/patch. */
    private val userIdByAllotmentId = ConcurrentHashMap<UUID, String>()
    private val userIdByOrgMemberId = ConcurrentHashMap<String, String>()

    override suspend fun listForVenue(venueId: UUID): List<StaffAllotment> =
        listForTarget("venue", venueId)

    override suspend fun listForTarget(targetType: String, targetId: UUID): List<StaffAllotment> =
        handler.runCatching {
            handler.unwrap(
                api.list(targetType = targetType, targetId = targetId.toString()),
            ).allotments.map { dto ->
                val remembered = userIdByAllotmentId[UUID.fromString(dto.id)]
                    ?: userIdByOrgMemberId[dto.orgMemberId]
                remember(dto.id, dto.orgMemberId, remembered)
                dto.toStaffAllotment(userId = remembered)
            }
        }

    override suspend fun listMine(): List<StaffAllotment> = handler.runCatching {
        handler.unwrap(api.list(mine = true)).allotments.map { dto ->
            val remembered = userIdByAllotmentId[UUID.fromString(dto.id)]
                ?: userIdByOrgMemberId[dto.orgMemberId]
            remember(dto.id, dto.orgMemberId, remembered)
            dto.toStaffAllotment(userId = remembered)
        }
    }

    override suspend fun get(id: UUID): StaffAllotment = handler.runCatching {
        val dto = handler.unwrap(api.get(id.toString()))
        val remembered = userIdByAllotmentId[id] ?: userIdByOrgMemberId[dto.orgMemberId]
        remember(dto.id, dto.orgMemberId, remembered)
        dto.toStaffAllotment(userId = remembered)
    }

    override suspend fun listForOrg(orgId: String): List<StaffAllotment> = handler.runCatching {
        handler.unwrap(api.list(orgId = orgId)).allotments.map { dto ->
            val remembered = userIdByAllotmentId[UUID.fromString(dto.id)]
                ?: userIdByOrgMemberId[dto.orgMemberId]
            remember(dto.id, dto.orgMemberId, remembered)
            dto.toStaffAllotment(userId = remembered)
        }
    }

    override suspend fun create(request: StaffAllotmentCreate): StaffAllotment = handler.runCatching {
        require(request.title.isNotBlank()) { "title is required" }
        val dto = handler.unwrap(
            api.create(
                CreateStaffAllotmentRequest(
                    orgId = request.orgId,
                    targetType = request.targetType,
                    targetId = request.targetId.toString(),
                    userId = request.userId,
                    title = request.title.trim(),
                    description = request.description?.trim()?.ifBlank { null },
                    status = request.status.toApiValue(),
                ),
            ),
        )
        remember(dto.id, dto.orgMemberId, request.userId)
        dto.toStaffAllotment(userId = request.userId)
    }

    override suspend fun update(id: UUID, patch: StaffAllotmentPatch): StaffAllotment =
        handler.runCatching {
            val dto = handler.unwrap(
                api.update(
                    id = id.toString(),
                    body = PatchStaffAllotmentRequest(
                        userId = patch.userId,
                        title = patch.title?.trim()?.also {
                            require(it.isNotEmpty()) { "title must be non-empty" }
                        },
                        description = patch.description,
                        status = patch.status?.toApiValue(),
                    ),
                ),
            )
            val userId = patch.userId
                ?: userIdByAllotmentId[id]
                ?: userIdByOrgMemberId[dto.orgMemberId]
            remember(dto.id, dto.orgMemberId, userId)
            dto.toStaffAllotment(userId = userId)
        }

    override suspend fun delete(id: UUID) {
        handler.runCatching {
            handler.unwrap(api.delete(id.toString()))
            userIdByAllotmentId.remove(id)
            Unit
        }
    }

    override suspend fun assignableMembers(orgId: String): List<StaffMember> =
        handler.runCatching {
            handler.unwrap(staffApi.list(orgId = orgId)).users
                .map { it.toStaffMember() }
                .sortedBy { it.name.lowercase() }
        }

    private fun remember(allotmentId: String, orgMemberId: String, userId: String?) {
        if (userId.isNullOrBlank()) return
        runCatching { UUID.fromString(allotmentId) }.getOrNull()?.let {
            userIdByAllotmentId[it] = userId
        }
        userIdByOrgMemberId[orgMemberId] = userId
    }
}
