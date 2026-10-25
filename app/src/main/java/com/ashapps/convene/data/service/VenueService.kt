package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.HubEventItem
import com.ashapps.convene.data.model.StatusCategory
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueDetail
import com.ashapps.convene.data.model.VenueDraft
import com.ashapps.convene.data.model.VenueStatusUpdate
import com.ashapps.convene.data.remote.OrgCatalog
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface VenueService {
    suspend fun fetchVenues(includeHidden: Boolean = false): List<Venue>
    suspend fun fetchUpcomingEvents(): List<HubEventItem>
    suspend fun fetchVenueDetail(id: UUID): VenueDetail
    suspend fun createVenue(draft: VenueDraft): Venue
    suspend fun updateVenue(id: UUID, draft: VenueDraft): Venue
    suspend fun hideVenue(id: UUID): Venue
    suspend fun showVenue(id: UUID): Venue
}

@Singleton
class MockVenueService @Inject constructor() : VenueService {
    private val lock = Mutex()

    override suspend fun fetchVenues(includeHidden: Boolean) = DebugMockLatency.maybeDelay(600).let {
        lock.withLock {
            MockVenueCatalog.venues.filter { includeHidden || !it.isHidden }
        }
    }

    override suspend fun fetchUpcomingEvents() = DebugMockLatency.maybeDelay(500).let {
        lock.withLock {
            MockVenueCatalog.events.map { event ->
                HubEventItem(
                    event,
                    MockVenueCatalog.venues.first { it.id == event.venueId }.name,
                )
            }
        }
    }

    override suspend fun fetchVenueDetail(id: UUID): VenueDetail = lock.withLock {
        DebugMockLatency.maybeDelay(400)
        VenueDetail(
            MockVenueCatalog.venues.first { it.id == id },
            MockVenueCatalog.events.filter { it.venueId == id },
        )
    }

    override suspend fun createVenue(draft: VenueDraft): Venue = lock.withLock {
        DebugMockLatency.maybeDelay(300)
        val orgId = draft.orgId ?: OrgCatalog.orgIdForVenueType(draft.venueType)
        val venue = Venue(
            id = UUID.randomUUID(),
            name = draft.name.trim(),
            description = draft.description.trim(),
            venueType = OrgCatalog.venueTypeForOrgId(orgId),
            latestStatusUpdate = VenueStatusUpdate(
                message = "Venue created",
                category = StatusCategory.INFO,
                createdAt = System.currentTimeMillis(),
            ),
            itemCount = 0,
            financeItemCount = 0,
            designItemCount = 0,
            orgId = orgId,
            isHidden = draft.isHidden,
        )
        MockVenueCatalog.venues.add(0, venue)
        venue
    }

    override suspend fun updateVenue(id: UUID, draft: VenueDraft): Venue = lock.withLock {
        DebugMockLatency.maybeDelay(300)
        val index = MockVenueCatalog.venues.indexOfFirst { it.id == id }
        require(index >= 0) { "Venue not found" }
        val existing = MockVenueCatalog.venues[index]
        val updated = existing.copy(
            name = draft.name.trim(),
            description = draft.description.trim(),
            isHidden = draft.isHidden,
        )
        MockVenueCatalog.venues[index] = updated
        updated
    }

    override suspend fun hideVenue(id: UUID): Venue = setHidden(id, true)

    override suspend fun showVenue(id: UUID): Venue = setHidden(id, false)

    private suspend fun setHidden(id: UUID, hidden: Boolean): Venue = lock.withLock {
        DebugMockLatency.maybeDelay(200)
        val index = MockVenueCatalog.venues.indexOfFirst { it.id == id }
        require(index >= 0) { "Venue not found" }
        val updated = MockVenueCatalog.venues[index].copy(isHidden = hidden)
        MockVenueCatalog.venues[index] = updated
        updated
    }
}
