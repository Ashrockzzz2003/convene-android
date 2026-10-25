package com.ashapps.convene.data.service

import com.ashapps.convene.access.AccessRules.canVenueWrite
import com.ashapps.convene.access.AccessRules.hasVertical
import com.ashapps.convene.access.AccessRules.isGeneral
import com.ashapps.convene.access.AccessRules.isSuper
import com.ashapps.convene.access.AccessRules.orgIdFor
import com.ashapps.convene.api.ApiException
import com.ashapps.convene.api.ApiFailure
import com.ashapps.convene.api.ApiHandler
import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueDetail
import com.ashapps.convene.data.model.VenueDraft
import com.ashapps.convene.data.remote.CreateVenueRequest
import com.ashapps.convene.data.remote.EventApi
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.data.remote.PatchVenueRequest
import com.ashapps.convene.data.remote.StatusUpdateApi
import com.ashapps.convene.data.remote.VenueApi
import com.ashapps.convene.data.remote.toHubEventItem
import com.ashapps.convene.data.remote.toVenue
import com.ashapps.convene.data.remote.toVenueEvent
import com.ashapps.convene.data.remote.toVenueStatusUpdate
import com.ashapps.convene.di.ConveneSession
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HttpVenueService @Inject constructor(
    private val venueApi: VenueApi,
    private val statusApi: StatusUpdateApi,
    private val eventApi: EventApi,
    private val session: ConveneSession,
    private val api: ApiHandler,
) : VenueService {

    override suspend fun fetchVenues(includeHidden: Boolean): List<Venue> {
        return api.runCatching {
            val user = session.currentUser.value
            if (user == null) return@runCatching emptyList()
            val hidden = if (includeHidden && (user.isSuper() || user.isGeneral())) true else null

            if (user.isSuper() || user.isGeneral()) {
                api.unwrap(venueApi.listVenues(includeHidden = hidden)).venues.map { it.toVenue() }
            } else {
                val orgIds = OrgCatalog.venueVerticals
                    .filter { user.hasVertical(it) }
                    .mapNotNull { slug -> user.orgIdFor(slug) ?: OrgCatalog.bySlug[slug] }
                    .distinct()
                orgIds.flatMap { orgId ->
                    api.unwrap(venueApi.listVenues(orgId = orgId, includeHidden = hidden))
                        .venues.map { it.toVenue() }
                }.distinctBy { it.id }
            }
        }
    }

    override suspend fun fetchUpcomingEvents(): List<HubEventItem> = api.runCatching {
        api.unwrap(eventApi.list()).events.map { it.toHubEventItem() }
    }

    override suspend fun fetchVenueDetail(id: UUID): VenueDetail {
        return api.runCatching {
            val venue = api.unwrap(venueApi.getVenue(id.toString())).toVenue()
            val latest = runCatching {
                api.unwrap(
                    statusApi.list(targetType = "venue", targetId = id.toString()),
                ).updates.firstOrNull()?.toVenueStatusUpdate()
            }.getOrNull()
            val events = runCatching {
                api.unwrap(eventApi.list(venueId = id.toString())).events.map { it.toVenueEvent() }
            }.getOrDefault(emptyList())
            VenueDetail(
                venue = if (latest != null) venue.copy(latestStatusUpdate = latest) else venue,
                events = events,
            )
        }
    }

    override suspend fun createVenue(draft: VenueDraft): Venue {
        requireCanWrite()
        return api.runCatching {
            val orgId = draft.orgId ?: OrgCatalog.orgIdForVenueType(draft.venueType)
            api.unwrap(
                venueApi.createVenue(
                    CreateVenueRequest(
                        orgId = orgId,
                        name = draft.name.trim(),
                        description = draft.description.trim().ifBlank { null },
                        isHidden = draft.isHidden,
                    ),
                ),
            ).toVenue()
        }
    }

    override suspend fun updateVenue(id: UUID, draft: VenueDraft): Venue {
        requireCanWrite()
        return api.runCatching {
            api.unwrap(
                venueApi.updateVenue(
                    id = id.toString(),
                    body = PatchVenueRequest(
                        name = draft.name.trim(),
                        description = draft.description.trim(),
                        isHidden = draft.isHidden,
                    ),
                ),
            ).toVenue()
        }
    }

    override suspend fun hideVenue(id: UUID): Venue {
        requireCanWrite()
        return api.runCatching {
            api.unwrap(venueApi.hideVenue(id.toString())).toVenue()
        }
    }

    override suspend fun showVenue(id: UUID): Venue {
        requireCanWrite()
        return api.runCatching {
            api.unwrap(
                venueApi.updateVenue(
                    id = id.toString(),
                    body = PatchVenueRequest(isHidden = false),
                ),
            ).toVenue()
        }
    }

    private fun requireCanWrite() {
        val user = session.currentUser.value
        if (user == null || !user.canVenueWrite()) {
            throw ApiException(ApiFailure.Forbidden())
        }
    }
}
