package com.ashapps.convene.data.service

import com.ashapps.convene.data.model.StatusCategory
import com.ashapps.convene.data.model.Venue
import com.ashapps.convene.data.model.VenueEvent
import com.ashapps.convene.data.model.VenueStatusUpdate
import com.ashapps.convene.data.model.VenueType
import com.ashapps.convene.data.remote.OrgCatalog
import java.util.UUID

object MockVenueCatalog {
    val hallId: UUID = uuid("A1000001-0000-4000-8000-000000000001")
    val prId: UUID = uuid("A1000002-0000-4000-8000-000000000002")
    val foodId: UUID = uuid("A1000003-0000-4000-8000-000000000003")
    val sponsorId: UUID = uuid("A1000004-0000-4000-8000-000000000004")
    private val now = System.currentTimeMillis()
    private fun venue(
        id: UUID,
        name: String,
        description: String,
        type: VenueType,
        message: String,
        items: Int,
        orgId: String,
    ) = Venue(
        id = id,
        name = name,
        description = description,
        venueType = type,
        latestStatusUpdate = VenueStatusUpdate(message, StatusCategory.INFO, now - 3_600_000),
        itemCount = items,
        financeItemCount = items / 2 + 2,
        designItemCount = items / 2 + 1,
        orgId = orgId,
    )

    val venues = mutableListOf(
        venue(
            hallId,
            "Main Auditorium",
            "Primary hall for keynotes and plenary sessions.",
            VenueType.HALL,
            "Final banner install in progress at the main entrance.",
            3,
            OrgCatalog.orgIdForVenueType(VenueType.HALL),
        ),
        venue(
            prId,
            "Media & Press Center",
            "Press briefings, interviews, and media operations.",
            VenueType.PR,
            "Press kit distribution underway.",
            5,
            OrgCatalog.orgIdForVenueType(VenueType.PR),
        ),
        venue(
            foodId,
            "Food Court A",
            "Multi-cuisine stalls and beverage counters.",
            VenueType.FOOD,
            "Lunch service started.",
            22,
            OrgCatalog.orgIdForVenueType(VenueType.FOOD),
        ),
        venue(
            sponsorId,
            "Platinum Lounge",
            "Exclusive sponsor meet-and-greet space.",
            VenueType.SPONSOR,
            "VIP check-in open.",
            8,
            OrgCatalog.orgIdForVenueType(VenueType.SPONSOR),
        ),
    )
    val events = mutableListOf(
        VenueEvent(
            uuid("E1000001-0000-4000-8000-000000000001"),
            hallId,
            "Opening Keynote",
            "Conference kickoff with keynote speakers.",
            now + 3_600_000,
            now + 10_800_000,
            3,
            "Sound check complete",
        ),
        VenueEvent(
            uuid("E1000002-0000-4000-8000-000000000002"),
            hallId,
            "Workshop Block A",
            "Parallel technical workshops.",
            now + 14_400_000,
            now + 21_600_000,
            5,
            "Seating layout in progress",
        ),
        VenueEvent(
            uuid("E1000003-0000-4000-8000-000000000003"),
            hallId,
            "Closing Ceremony",
            startTime = now + 86_400_000,
            endTime = now + 90_000_000,
            speakerCount = 2,
            statusSummary = "No status update yet",
        ),
    )
}
