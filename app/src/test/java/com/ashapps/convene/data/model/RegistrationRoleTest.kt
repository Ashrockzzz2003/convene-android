package com.ashapps.convene.data.model

import com.ashapps.convene.ui.users.RegistrationsUiState
import com.ashapps.convene.ui.users.StayFilter
import com.ashapps.convene.ui.users.activeFilterCount
import com.ashapps.convene.ui.users.filterRegistrations
import com.ashapps.convene.ui.users.groupRegistrationsByRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistrationRoleTest {
    @Test
    fun mapsPartnerCategoryStringsToConferenceRoles() {
        assertEquals(ConferenceRole.PAPER_AUTHOR, "Paper Authors (ACM)".toRegistrationConferenceRole())
        assertEquals(ConferenceRole.WORKING_GROUP, "Working Group".toRegistrationConferenceRole())
        assertEquals(ConferenceRole.KEYNOTE_SPEAKER, "KEYNOTE_SPEAKER".toRegistrationConferenceRole())
        assertEquals(ConferenceRole.PROGRAM_CHAIR, "Program chair".toRegistrationConferenceRole())
        assertNull("Volunteer".toRegistrationConferenceRole())
    }

    @Test
    fun registrationUsesCategoryWhenApiOmitsRole() {
        val person = Registration(
            email = "ada@example.com",
            name = "Ada Lovelace",
            category = "Paper Authors (ACM)",
        )
        assertEquals(ConferenceRole.PAPER_AUTHOR, person.resolvedRole)
        assertEquals("Paper author", person.roleLabel)
    }

    @Test
    fun filtersAndGroupsByConferenceRole() {
        val people = listOf(
            Registration("ada@example.com", "Ada", category = "Paper Authors (ACM)"),
            Registration("wg@example.com", "Wei", category = "Working Group"),
            Registration("vol@example.com", "Val", category = "Volunteer"),
        )
        val authors = filterRegistrations(people, stay = null, role = ConferenceRole.PAPER_AUTHOR, unassignedOnly = false)
        assertEquals(listOf("Ada"), authors.map { it.name })

        val unassigned = filterRegistrations(people, stay = StayFilter.WITHOUT, role = null, unassignedOnly = true)
        assertEquals(listOf("Val"), unassigned.map { it.name })

        val groups = groupRegistrationsByRole(people)
        assertEquals(listOf("Paper author", "Working group", "Unassigned"), groups.map { it.title })
        assertTrue(groups.first().role?.isProgram == true)
    }

    @Test
    fun countsActiveRegistrationFilters() {
        val empty = RegistrationsUiState()
        assertEquals(0, empty.activeFilterCount())
        assertEquals(
            2,
            empty.copy(
                status = RegistrationStatus.DONE,
                role = ConferenceRole.PAPER_AUTHOR,
            ).activeFilterCount(),
        )
    }
}
