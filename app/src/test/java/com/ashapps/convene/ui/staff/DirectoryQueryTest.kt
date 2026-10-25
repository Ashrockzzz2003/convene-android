package com.ashapps.convene.ui.staff

import com.ashapps.convene.data.model.ConferenceRole
import com.ashapps.convene.data.model.StaffCategory
import com.ashapps.convene.data.model.Vertical
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DirectoryQueryTest {
    @Test
    fun parsesRoleTypeOrgAndLeavesFreeText() {
        val parsed = parseDirectoryQuery("role:keynote type:faculty org:hall Meera")
        assertEquals("Meera", parsed.text)
        assertEquals(ConferenceRole.KEYNOTE_SPEAKER, parsed.role)
        assertEquals(StaffCategory.FACULTY, parsed.type)
        assertEquals(Vertical.HALL, parsed.org)
    }

    @Test
    fun mapsDesignAliasAndIgnoresUnknownTokens() {
        val parsed = parseDirectoryQuery("org:design type:intern")
        assertEquals("", parsed.text)
        assertEquals(Vertical.DESIGN, parsed.org)
        assertNull(parsed.type)
        assertNull(parsed.role)
    }
}
