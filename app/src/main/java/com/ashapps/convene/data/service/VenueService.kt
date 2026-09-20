package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface VenueService {
    suspend fun fetchVenues(): List<Venue>
    suspend fun fetchUpcomingEvents(): List<HubEventItem>
    suspend fun fetchVenueDetail(id: UUID): VenueDetail
}
@Singleton
class MockVenueService @Inject constructor() : VenueService {
    override suspend fun fetchVenues() = DebugMockLatency.maybeDelay(600).let { MockVenueCatalog.venues }
    override suspend fun fetchUpcomingEvents() = DebugMockLatency.maybeDelay(500).let {
        MockVenueCatalog.events.map { event -> HubEventItem(event, MockVenueCatalog.venues.first { it.id == event.venueId }.name) }
    }
    override suspend fun fetchVenueDetail(id: UUID): VenueDetail {
        DebugMockLatency.maybeDelay(400)
        return VenueDetail(MockVenueCatalog.venues.first { it.id == id }, MockVenueCatalog.events.filter { it.venueId == id })
    }
}
