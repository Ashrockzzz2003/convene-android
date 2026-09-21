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

    @Test fun transportAssignCompleteAndCancel() = runTest {
        val service = MockTransportService()
        val newTask = service.fetchTransportTasks().first { it.status == TransportRequestStatus.NEW }
        service.assignFleet(newTask.id, TransportFleetAssignment("TN 01 AA 0001", "Driver", "9000000000", "Sedan"))
        assertEquals(TransportRequestStatus.ALLOTTED, service.fetchTransportTask(newTask.id).status)

        service.assignFleet(
            newTask.id,
            TransportFleetAssignment("TN 01 AA 0002", "Driver 2", "9000000001", "Innova"),
        )
        assertEquals("TN 01 AA 0002", service.fetchTransportTask(newTask.id).fleet?.registrationNumber)

        service.clearAllotment(newTask.id)
        assertEquals(TransportRequestStatus.NEW, service.fetchTransportTask(newTask.id).status)
        assertNull(service.fetchTransportTask(newTask.id).fleet)

        service.assignFleet(newTask.id, TransportFleetAssignment("TN 01 AA 0001", "Driver", "9000000000", "Sedan"))
        service.cancelRequest(newTask.id, "Guest delayed")
        assertEquals(TransportRequestStatus.CANCELLED, service.fetchTransportTask(newTask.id).status)

        service.reopenAsNew(newTask.id)
        assertEquals(TransportRequestStatus.NEW, service.fetchTransportTask(newTask.id).status)

        service.assignFleet(newTask.id, TransportFleetAssignment("TN 01 AA 0001", "Driver", "9000000000", "Sedan"))
        service.cancelRequest(newTask.id, "Again")
        service.reopenAsAllotted(newTask.id)
        assertEquals(TransportRequestStatus.ALLOTTED, service.fetchTransportTask(newTask.id).status)

        service.completeRequest(newTask.id)
        assertEquals(TransportRequestStatus.DONE, service.fetchTransportTask(newTask.id).status)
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
