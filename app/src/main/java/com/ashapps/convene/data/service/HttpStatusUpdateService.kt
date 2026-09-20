package com.ashapps.convene.data.service

import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.StatusTarget
import com.ashapps.convene.data.model.StatusTargetType
import com.ashapps.convene.data.model.StatusUpdateEntry
import com.ashapps.convene.data.remote.CreateStatusUpdateRequest
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.remote.PatchStatusUpdateRequest
import com.ashapps.convene.data.remote.StatusUpdateApi
import com.ashapps.convene.data.remote.VenueApi
import com.ashapps.convene.data.remote.toApiTargetType
import com.ashapps.convene.data.remote.toApiValue
import com.ashapps.convene.data.remote.toStatusUpdateEntry
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpStatusUpdateService @Inject constructor(
    private val statusApi: StatusUpdateApi,
    private val venueApi: VenueApi,
    private val api: ApiHandler,
) : StatusUpdateService {

    override suspend fun list(target: StatusTarget): List<StatusUpdateEntry> = api.runCatching {
        api.unwrap(
            statusApi.list(
                targetType = target.type.toApiTargetType(),
                targetId = target.id.toString(),
            ),
        ).updates.map { it.toStatusUpdateEntry() }
    }

    override suspend fun create(entry: StatusUpdateEntry) {
        api.runCatching {
            val orgId = entry.orgId ?: resolveOrgId(entry.target)
            api.unwrap(
                statusApi.create(
                    CreateStatusUpdateRequest(
                        orgId = orgId,
                        targetType = entry.target.type.toApiTargetType(),
                        targetId = entry.target.id.toString(),
                        message = entry.message.trim(),
                        title = entry.title,
                        category = entry.category.toApiValue(),
                        severity = entry.severity.toApiValue(),
                    ),
                ),
            )
            Unit
        }
    }

    override suspend fun update(entry: StatusUpdateEntry) {
        api.runCatching {
            api.unwrap(
                statusApi.update(
                    id = entry.id.toString(),
                    body = PatchStatusUpdateRequest(
                        title = entry.title,
                        message = entry.message.trim(),
                        category = entry.category.toApiValue(),
                        severity = entry.severity.toApiValue(),
                    ),
                ),
            )
            Unit
        }
    }

    override suspend fun delete(id: UUID, target: StatusTarget) {
        api.runCatching {
            api.unwrap(statusApi.delete(id.toString()))
            Unit
        }
    }

    private suspend fun resolveOrgId(target: StatusTarget): String = when (target.type) {
        StatusTargetType.VENUE ->
            api.unwrap(venueApi.getVenue(target.id.toString())).orgId
        StatusTargetType.EVENT ->
            OrgCatalog.bySlug.getValue(com.ashapps.convene.access.AccessRules.OrgSlug.Hall)
        StatusTargetType.TRANSPORT ->
            OrgCatalog.bySlug.getValue(com.ashapps.convene.access.AccessRules.OrgSlug.Transport)
        StatusTargetType.ACCOMMODATION_POOL,
        StatusTargetType.ACCOMMODATION_ROOM,
        ->
            OrgCatalog.bySlug.getValue(com.ashapps.convene.access.AccessRules.OrgSlug.Accommodation)
        StatusTargetType.POSTER ->
            OrgCatalog.bySlug.getValue(com.ashapps.convene.access.AccessRules.OrgSlug.Pr)
        else -> error("Status updates for ${target.type} are not supported yet.")
    }
}
