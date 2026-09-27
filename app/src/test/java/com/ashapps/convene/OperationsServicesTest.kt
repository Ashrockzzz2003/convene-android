package com.ashapps.convene

import com.ashapps.convene.data.model.*
import com.ashapps.convene.data.service.*
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class OperationsServicesTest {
    @Test fun staffSaveAndDelete() = runTest {
        val service = MockStaffService()
        val member = StaffMember(name = "Test Person", email = "test@example.com", category = StaffCategory.OTHER)
        val created = service.saveMember(member)
        assertEquals("mock-staff-pass", created.provisionalPassword)
        assertTrue(service.listMembers("Test").any { it.id == member.id })
        val updated = service.saveMember(member.copy(name = "Updated", phone = "+91000"))
        assertNull(updated.provisionalPassword)
        assertEquals("+91000", service.listMembers("Updated").single().phone)
        service.deleteMember(member.id)
        assertFalse(service.listMembers().any { it.id == member.id })
    }

    @Test fun statusCreateAndDelete() = runTest {
        val service = MockStatusUpdateService()
        val target = StatusTarget(StatusTargetType.VENUE, MockVenueCatalog.hallId)
        val entry = StatusUpdateEntry(target = target, message = "Ready")
        service.create(entry)
        assertEquals(1, service.list(target).size)
        service.delete(entry.id, target)
        assertTrue(service.list(target).isEmpty())
    }

    @Test fun notifySendPersistsHistory() = runTest {
        val service = MockNotifyService()
        val scope = NotificationScope(StatusTargetType.EVENT, UUID.randomUUID())
        service.send(NotificationDraft("Gate update", "Doors are open"), scope, "Ops")
        assertEquals("Gate update", service.sentNotifications(scope).single().subject)
    }

    @Test fun hubCatalogAndEntriesMutate() = runTest {
        assertEquals("Main Auditorium", MockVenueService().fetchVenues().first().name)
        val service = MockEventService()
        val eventId = MockVenueCatalog.events.first().id
        val entry = service.addAdHocEntry(eventId, EventEntryDraft("Walk In"), "Gate")
        assertTrue(service.fetchEntries(eventId).any { it.id == entry.id })
        service.removeEntry(entry.id, eventId)
        assertFalse(service.fetchEntries(eventId).any { it.id == entry.id })
    }

    @Test fun transportLegsAssignCompleteCancelAndScheduleDrop() = runTest {
        val service = MockTransportService()
        val pickup = TransportLeg.PICKUP
        val fleet = TransportFleetAssignment("TN 01 AA 0001", "Driver", "9000000000", "Sedan")
        val request = service.fetchRequests().first { it.pickup?.status == LegStatus.SCHEDULED && it.drop == null }
        fun leg(r: CabRequest, which: TransportLeg) = requireNotNull(r.leg(which))

        service.allot(request.id, pickup, CabType.COLLEGE, fleet)
        var current = service.fetchRequest(request.id)
        assertEquals(LegStatus.ALLOTTED, leg(current, pickup).status)
        assertEquals(CabType.COLLEGE, leg(current, pickup).cabType)

        service.unallot(request.id, pickup)
        current = service.fetchRequest(request.id)
        assertEquals(LegStatus.SCHEDULED, leg(current, pickup).status)
        assertNull(leg(current, pickup).fleet)

        service.allot(request.id, pickup, CabType.PRIVATE, fleet)
        service.cancel(request.id, pickup, "Guest delayed")
        current = service.fetchRequest(request.id)
        assertEquals(LegStatus.CANCELLED, leg(current, pickup).status)
        assertEquals(TransportDerivedStatus.CANCELLED, current.status)

        service.reopen(request.id, pickup, keepCab = true)
        assertEquals(LegStatus.ALLOTTED, leg(service.fetchRequest(request.id), pickup).status)

        val zeroKm = runCatching { service.complete(request.id, pickup, 0.0) }.exceptionOrNull()
        assertTrue(zeroKm is IllegalArgumentException)
        service.complete(request.id, pickup, 24.5)
        current = service.fetchRequest(request.id)
        assertEquals(LegStatus.DONE, leg(current, pickup).status)
        assertEquals(24.5, leg(current, pickup).distanceKm!!, 0.0)
        assertEquals(TransportDerivedStatus.COMPLETED, current.status)

        service.schedule(
            request.id,
            TransportLeg.DROP,
            LegSchedule(TransportLocation.AB3_FRONT_DESK, System.currentTimeMillis() + 86_400_000),
        )
        current = service.fetchRequest(request.id)
        assertEquals(LegStatus.SCHEDULED, leg(current, TransportLeg.DROP).status)
        assertEquals(TransportDerivedStatus.OPEN, current.status)
    }

    @Test fun guestSelfBookingAllowsOneActiveRequestAndFollowsDeskChanges() = runTest {
        val service = MockTransportService()
        assertNull(service.fetchMine())

        val draft = CabRequestDraft(
            guestName = "Meera",
            guestEmail = "",
            pickup = LegSchedule(TransportLocation.AIRPORT, System.currentTimeMillis() + 3_600_000),
        )
        val mine = service.createMine(draft)
        assertEquals(LegStatus.SCHEDULED, mine.pickup!!.status)
        assertEquals(mine.id, service.fetchMine()!!.id)
        assertTrue(service.fetchRequests().any { it.id == mine.id })

        val second = runCatching { service.createMine(draft) }.exceptionOrNull()
        assertTrue(second is IllegalArgumentException)

        val fleet = TransportFleetAssignment("TN 01 AA 0001", "Kumar", "9000000000", "Innova")
        service.allot(mine.id, TransportLeg.PICKUP, CabType.COLLEGE, fleet)
        assertEquals("Kumar", service.fetchMine()!!.pickup!!.fleet!!.driverName)

        service.complete(mine.id, TransportLeg.PICKUP, 30.0)
        assertNull(service.fetchMine())
        assertEquals(LegStatus.SCHEDULED, service.createMine(draft).pickup!!.status)
    }

    @Test fun guestCanAddMoveAndCancelLegsUntilADriverIsAssigned() = runTest {
        val service = MockTransportService()
        val hour = 3_600_000L
        val start = System.currentTimeMillis()
        val mine = service.createMine(
            CabRequestDraft(guestName = "Meera", guestEmail = "", pickup = LegSchedule(TransportLocation.AIRPORT, start + hour)),
        )

        val withDrop = service.scheduleMine(TransportLeg.DROP, LegSchedule(TransportLocation.RAILWAY_STATION, start + 48 * hour))
        assertEquals(LegStatus.SCHEDULED, withDrop.drop!!.status)
        assertEquals(TransportLocation.RAILWAY_STATION, withDrop.drop!!.location)

        val moved = service.scheduleMine(TransportLeg.PICKUP, LegSchedule(TransportLocation.AIRPORT, start + 2 * hour))
        assertEquals(start + 2 * hour, moved.pickup!!.expectedAt)

        val fleet = TransportFleetAssignment("TN 01 AA 0001", "Kumar", "9000000000", "Innova")
        service.allot(mine.id, TransportLeg.PICKUP, CabType.COLLEGE, fleet)
        assertTrue(runCatching { service.cancelMine(TransportLeg.PICKUP, "Plans changed") }.exceptionOrNull() is IllegalArgumentException)

        val dropCancelled = service.cancelMine(TransportLeg.DROP, "Plans changed")
        assertEquals(LegStatus.CANCELLED, dropCancelled.drop!!.status)
        assertEquals(LegStatus.SCHEDULED, service.scheduleMine(TransportLeg.DROP, LegSchedule(TransportLocation.AIRPORT, start + 50 * hour)).drop!!.status)
    }

    @Test fun guestChangeOfPlansOnAllottedLeg() = runTest {
        val service = MockTransportService()
        val hour = 3_600_000L
        val start = System.currentTimeMillis()
        val mine = service.createMine(
            CabRequestDraft(guestName = "Meera", guestEmail = "", pickup = LegSchedule(TransportLocation.AIRPORT, start + hour)),
        )
        val fleet = TransportFleetAssignment("TN 01 AA 0001", "Kumar", "9000000000", "Innova")
        service.allot(mine.id, TransportLeg.PICKUP, CabType.COLLEGE, fleet)

        val asked = service.requestChangeMine(
            TransportLeg.PICKUP,
            ChangeRequestIntent.RESCHEDULE,
            "Flight delayed",
            LegSchedule(TransportLocation.AIRPORT, start + 3 * hour),
        )
        assertEquals(ChangeRequestIntent.RESCHEDULE, asked.pickup!!.changeRequest!!.intent)
        assertEquals(LegStatus.ALLOTTED, asked.pickup!!.status)
        assertEquals(start + 3 * hour, asked.pickup!!.changeRequest!!.proposedSchedule!!.expectedAt)

        val replaced = service.requestChangeMine(
            TransportLeg.PICKUP,
            ChangeRequestIntent.CANCEL,
            "Plans changed",
        )
        assertEquals(ChangeRequestIntent.CANCEL, replaced.pickup!!.changeRequest!!.intent)
        assertNull(replaced.pickup!!.changeRequest!!.proposedSchedule)

        val withdrawn = service.withdrawChangeMine(TransportLeg.PICKUP)
        assertNull(withdrawn.pickup!!.changeRequest)
        assertEquals(LegStatus.ALLOTTED, withdrawn.pickup!!.status)

        service.requestChangeMine(TransportLeg.PICKUP, ChangeRequestIntent.CANCEL, "Never mind")
        service.cancel(mine.id, TransportLeg.PICKUP, "Guest asked")
        assertNull(service.fetchRequest(mine.id).pickup!!.changeRequest)
        assertEquals(LegStatus.CANCELLED, service.fetchRequest(mine.id).pickup!!.status)
    }

    @Test fun stayFinanceAndPostersExposeStableSeeds() = runTest {
        assertEquals("North Residency", MockAccommodationService().fetchPools().first().name)
        assertEquals(18_750_000L, MockFinanceService().fetchProcurements().first().amount.paise)
        assertEquals("Main entrance banner", MockPosterService().fetchPosters().first().title)
    }

    /** Guards post-login crash: every mock service must construct with valid UUID seeds. */
    @Test fun allMockServicesConstruct() {
        MockStaffService()
        MockStatusUpdateService()
        MockNotifyService()
        MockVenueService()
        MockEventService()
        MockTransportService()
        MockAccommodationService()
        MockFinanceService()
        MockPosterService()
        assertEquals(4, MockVenueCatalog.venues.size)
    }
}
