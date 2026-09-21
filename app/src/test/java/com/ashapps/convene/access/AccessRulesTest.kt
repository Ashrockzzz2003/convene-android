package com.ashapps.convene.access

import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.access.AccessRules.Perm
import com.ashapps.convene.access.AccessRules.can
import com.ashapps.convene.access.AccessRules.canStaffRead
import com.ashapps.convene.access.AccessRules.canStaffWrite
import com.ashapps.convene.access.AccessRules.canStaffWriteAnywhere
import com.ashapps.convene.access.AccessRules.canVenueWrite
import com.ashapps.convene.access.AccessRules.hasVertical
import com.ashapps.convene.access.AccessRules.staffWritableVerticals
import com.ashapps.convene.access.AccessRules.visibleMainTabs
import com.ashapps.convene.data.model.OrgMembership
import com.ashapps.convene.data.model.User
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.navigation.MainTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessRulesTest {

    private val transportOrg = "org-transport"
    private val financeOrg = "org-finance"

    @Test
    fun superAdmin_seesAllTabs_andCanVenueWrite() {
        val user = User(email = "super@x.com", isPlatformAdministrator = true)
        assertEquals(
            listOf(MainTab.Hub, MainTab.Transport, MainTab.Stay, MainTab.Finance, MainTab.PR),
            user.visibleMainTabs(),
        )
        assertTrue(user.canVenueWrite())
        assertTrue(user.can(Perm.PROCUREMENT_APPROVE, financeOrg))
    }

    @Test
    fun generalAdmin_seesAllTabs_andCanVenueWriteAnyOrg() {
        val user = User(email = "ga@x.com", isGeneralAdmin = true)
        assertTrue(user.hasVertical(OrgSlug.Finance))
        assertTrue(user.canVenueWrite())
        assertTrue(user.can(Perm.VENUE_WRITE, financeOrg))
        assertTrue(user.can(Perm.TRANSPORT_ALLOT, transportOrg))
    }

    @Test
    fun transportAdmin_onlyTransportTab_cannotApproveFinance() {
        val user = User(
            email = "ta@x.com",
            memberships = listOf(
                OrgMembership(transportOrg, "transport", "admin"),
            ),
        )
        assertEquals(listOf(MainTab.Transport), user.visibleMainTabs())
        assertTrue(user.can(Perm.TRANSPORT_ALLOT, transportOrg))
        assertFalse(user.can(Perm.PROCUREMENT_APPROVE, financeOrg))
        assertFalse(user.canVenueWrite())
        assertFalse(user.hasVertical(OrgSlug.Finance))
    }

    @Test
    fun accommodationAdmin_onlyStayTab() {
        val user = User(
            email = "stay@x.com",
            memberships = listOf(
                OrgMembership("org-accommodation", "accommodation", "admin"),
            ),
        )
        assertEquals(listOf(MainTab.Stay), user.visibleMainTabs())
        assertFalse(user.canVenueWrite())
    }

    @Test
    fun financeMember_readOnlyFinance_noApprove() {
        val user = User(
            email = "fm@x.com",
            memberships = listOf(
                OrgMembership(financeOrg, "finance", "member"),
            ),
        )
        assertEquals(listOf(MainTab.Finance), user.visibleMainTabs())
        assertTrue(user.can(Perm.PROCUREMENT_READ, financeOrg))
        assertFalse(user.can(Perm.PROCUREMENT_APPROVE, financeOrg))
        assertFalse(user.can(Perm.BILL_WRITE, financeOrg))
    }

    @Test
    fun hallAdmin_seesHub_notDedicatedOpsTabs() {
        val user = User(
            email = "hall@x.com",
            memberships = listOf(OrgMembership("org-hall", "hall", "admin")),
        )
        assertEquals(listOf(MainTab.Hub), user.visibleMainTabs())
    }

    @Test
    fun foodOrgAdmin_canStaffWrite_memberCannot() {
        val foodOrg = "org-food"
        val admin = User(
            email = "fa@x.com",
            memberships = listOf(OrgMembership(foodOrg, "food", "admin")),
        )
        val member = User(
            email = "fm@x.com",
            memberships = listOf(OrgMembership(foodOrg, "food", "member")),
        )
        assertTrue(admin.canStaffWrite(foodOrg))
        assertTrue(admin.canStaffRead(foodOrg))
        assertTrue(admin.canStaffWriteAnywhere())
        assertTrue(member.canStaffRead(foodOrg))
        assertFalse(member.canStaffWrite(foodOrg))
        assertFalse(member.canStaffWriteAnywhere())
    }

    @Test
    fun staffWritableVerticals_superAndGeneral_all_verticalAdmin_onlyOwn() {
        val all = Vertical.entries.toSet()
        val superUser = User(email = "super@x.com", isPlatformAdministrator = true)
        val general = User(email = "ga@x.com", isGeneralAdmin = true)
        val foodAdmin = User(
            email = "fa@x.com",
            memberships = listOf(OrgMembership("org-food", "food", "admin")),
        )
        val foodMember = User(
            email = "fm@x.com",
            memberships = listOf(OrgMembership("org-food", "food", "member")),
        )
        assertEquals(all, superUser.staffWritableVerticals())
        assertEquals(all, general.staffWritableVerticals())
        assertEquals(setOf(Vertical.FOOD), foodAdmin.staffWritableVerticals())
        assertTrue(foodMember.staffWritableVerticals().isEmpty())
    }
}
