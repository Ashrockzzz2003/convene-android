package com.ashapps.convene.access

import com.ashapps.convene.data.model.ApprovalDecisionStatus
import com.ashapps.convene.data.model.ApprovalReviewer
import com.ashapps.convene.data.model.OrgMembership
import com.ashapps.convene.data.model.User
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.remote.OrgCatalog
import com.ashapps.convene.navigation.MainTab
import java.util.UUID

/**
 * UX-only ACL mirror of backend `config/acl/roles.yaml`.
 * Update when that file changes. API remains the authority (403).
 */
object AccessRules {

    enum class OrgSlug(val apiValue: String) {
        Hall("hall"),
        Transport("transport"),
        Accommodation("accommodation"),
        Finance("finance"),
        Pr("pr"),
        Design("design"),
        Food("food"),
        Sponsor("sponsor"),
        ;

        companion object {
            fun fromApi(value: String): OrgSlug? =
                entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) }
        }
    }

    object Perm {
        const val VENUE_READ = "venue.read"
        const val VENUE_WRITE = "venue.write"
        const val VENUE_NOTIFY = "venue.notify"
        const val VENUE_STATUS_WRITE = "venue.status.write"
        const val VENUE_STAFF_WRITE = "venue.staff.write"
        const val EVENT_READ = "event.read"
        const val EVENT_WRITE = "event.write"
        const val EVENT_NOTIFY = "event.notify"
        const val EVENT_STATUS_WRITE = "event.status.write"
        const val EVENT_STAFF_WRITE = "event.staff.write"
        const val EVENT_ENTRY_WRITE = "event.entry.write"
        const val STAFF_READ = "staff.read"
        const val STAFF_WRITE = "staff.write"
        const val STATUS_READ = "status.read"
        const val STATUS_WRITE = "status.write"
        const val NOTIFY_SEND = "notify.send"
        const val NOTIFY_READ = "notify.read"
        const val TRANSPORT_READ = "transport.read"
        const val TRANSPORT_REQUEST = "transport.request"
        const val TRANSPORT_ALLOT = "transport.allot"
        const val TRANSPORT_NOTIFY = "transport.notify"
        const val ACCOMMODATION_POOL_READ = "accommodation.pool.read"
        const val ACCOMMODATION_POOL_WRITE = "accommodation.pool.write"
        const val ACCOMMODATION_ROOM_WRITE = "accommodation.room.write"
        const val ACCOMMODATION_ALLOT = "accommodation.allot"
        const val ACCOMMODATION_REQUEST = "accommodation.request"
        const val PROCUREMENT_READ = "procurement.read"
        const val PROCUREMENT_WRITE = "procurement.write"
        const val PROCUREMENT_APPROVE = "procurement.approve"
        const val PROCUREMENT_COMMENT = "procurement.comment"
        const val BILL_READ = "bill.read"
        const val BILL_WRITE = "bill.write"
        const val POSTER_READ = "poster.read"
        const val POSTER_WRITE = "poster.write"
        const val POSTER_REVIEW = "poster.review"
    }

    val ADMIN_PERMS: Set<String> = setOf(
        Perm.VENUE_READ, Perm.VENUE_NOTIFY, Perm.VENUE_STATUS_WRITE, Perm.VENUE_STAFF_WRITE,
        Perm.EVENT_READ, Perm.EVENT_WRITE, Perm.EVENT_NOTIFY, Perm.EVENT_STATUS_WRITE,
        Perm.EVENT_STAFF_WRITE, Perm.EVENT_ENTRY_WRITE,
        Perm.STAFF_READ, Perm.STAFF_WRITE,
        Perm.STATUS_READ, Perm.STATUS_WRITE,
        Perm.NOTIFY_SEND, Perm.NOTIFY_READ,
        Perm.TRANSPORT_READ, Perm.TRANSPORT_REQUEST, Perm.TRANSPORT_ALLOT, Perm.TRANSPORT_NOTIFY,
        Perm.ACCOMMODATION_POOL_READ, Perm.ACCOMMODATION_POOL_WRITE, Perm.ACCOMMODATION_ROOM_WRITE,
        Perm.ACCOMMODATION_ALLOT, Perm.ACCOMMODATION_REQUEST,
        Perm.PROCUREMENT_READ, Perm.PROCUREMENT_WRITE, Perm.PROCUREMENT_APPROVE, Perm.PROCUREMENT_COMMENT,
        Perm.BILL_READ, Perm.BILL_WRITE,
        Perm.POSTER_READ, Perm.POSTER_WRITE, Perm.POSTER_REVIEW,
    )

    val MEMBER_PERMS: Set<String> = setOf(
        Perm.VENUE_READ, Perm.VENUE_NOTIFY, Perm.VENUE_STATUS_WRITE,
        Perm.EVENT_READ, Perm.EVENT_NOTIFY, Perm.EVENT_STATUS_WRITE, Perm.EVENT_ENTRY_WRITE,
        Perm.STAFF_READ,
        Perm.STATUS_READ, Perm.STATUS_WRITE,
        Perm.NOTIFY_SEND, Perm.NOTIFY_READ,
        Perm.TRANSPORT_READ, Perm.TRANSPORT_NOTIFY,
        Perm.ACCOMMODATION_POOL_READ,
        Perm.PROCUREMENT_READ, Perm.PROCUREMENT_WRITE, Perm.PROCUREMENT_COMMENT,
        Perm.BILL_READ, Perm.BILL_WRITE,
        Perm.POSTER_READ, Perm.POSTER_WRITE,
    )

    val GENERAL_ADMIN_PERMS: Set<String> = ADMIN_PERMS + Perm.VENUE_WRITE

    private val tabBySlug: Map<OrgSlug, MainTab> = mapOf(
        OrgSlug.Transport to MainTab.Transport,
        OrgSlug.Accommodation to MainTab.Stay,
        OrgSlug.Finance to MainTab.Finance,
        OrgSlug.Pr to MainTab.PR,
    )

    fun User.isSuper(): Boolean = isPlatformAdministrator
    fun User.isGeneral(): Boolean = isGeneralAdmin

    fun User.membershipsFor(slug: OrgSlug): List<OrgMembership> =
        memberships.filter { it.orgSlug.equals(slug.apiValue, ignoreCase = true) }

    fun User.hasVertical(slug: OrgSlug): Boolean =
        isSuper() || isGeneral() || membershipsFor(slug).isNotEmpty()

    fun User.hasAnyDeskVertical(): Boolean =
        isSuper() || isGeneral() || memberships.any { OrgSlug.fromApi(it.orgSlug) != null }

    fun User.isGuest(): Boolean =
        !isSuper() && !isGeneral() && memberships.isEmpty()

    fun User.orgIdFor(slug: OrgSlug): String? =
        membershipsFor(slug).firstOrNull()?.orgId

    fun User.can(permission: String, resourceOrgId: String?): Boolean {
        if (isSuper()) return true
        if (isGeneral() && permission in GENERAL_ADMIN_PERMS) return true
        if (resourceOrgId == null) return false
        for (m in memberships) {
            if (m.orgId != resourceOrgId) continue
            val rolePerms = when (m.role.lowercase()) {
                "admin" -> ADMIN_PERMS
                "member" -> MEMBER_PERMS
                else -> emptySet()
            }
            if (permission in rolePerms) return true
        }
        return false
    }

    fun User.canVenueWrite(): Boolean = isSuper() || isGeneral()

    /** Create/edit events on hall venues — hall admin or general/super. */
    fun User.canEventWrite(): Boolean = can(Perm.EVENT_WRITE, orgIdFor(OrgSlug.Hall))

    fun User.canStaffRead(orgId: String?): Boolean = can(Perm.STAFF_READ, orgId)

    fun User.canStaffWrite(orgId: String?): Boolean = can(Perm.STAFF_WRITE, orgId)

    fun User.canStaffWriteAnywhere(): Boolean =
        isSuper() || isGeneral() || memberships.any { canStaffWrite(it.orgId) }

    fun User.canStaffReadAnywhere(): Boolean =
        isSuper() || isGeneral() || memberships.any { canStaffRead(it.orgId) }

    /**
     * Orgs this user may attach/detach on staff create/update.
     * General/super → every vertical. Vertical admins → only orgs they have `staff.write` on.
     */
    fun User.staffWritableVerticals(): Set<Vertical> {
        if (isSuper() || isGeneral()) return Vertical.entries.toSet()
        return memberships.mapNotNull { membership ->
            if (!canStaffWrite(membership.orgId)) return@mapNotNull null
            membership.orgSlug.toVerticalOrNull()
        }.toSet()
    }

    private fun String.toVerticalOrNull(): Vertical? = when (trim().lowercase()) {
        "hall" -> Vertical.HALL
        "pr" -> Vertical.PR
        "food" -> Vertical.FOOD
        "sponsor" -> Vertical.SPONSOR
        "transport" -> Vertical.TRANSPORT
        "accommodation" -> Vertical.ACCOMMODATION
        "finance" -> Vertical.FINANCE
        "design" -> Vertical.DESIGN
        else -> null
    }

    fun User.canStatusWrite(orgId: String?): Boolean = can(Perm.STATUS_WRITE, orgId)

    fun User.canAllotTransport(orgId: String): Boolean =
        can(Perm.TRANSPORT_ALLOT, orgId)

    fun User.canApproveProcurement(orgId: String): Boolean =
        can(Perm.PROCUREMENT_APPROVE, orgId)

    fun User.canDispatchProcurement(financeOrgId: String): Boolean =
        isSuper() || isGeneral() || canApproveProcurement(financeOrgId)

    /**
     * Mirrors backend RecordDecision / open-slot rules for the current pending
     * mandatory stage (or a pending optional chip assigned to this user).
     */
    fun User.canActOnFinanceReview(reviewers: List<ApprovalReviewer>): Boolean {
        if (isSuper() || isGeneral()) return true
        val uid = id
        if (reviewers.any {
                it.userId.toString() == uid &&
                    it.kind.isOptionalLike &&
                    it.status == ApprovalDecisionStatus.PENDING
            }
        ) {
            return true
        }
        val current = reviewers
            .filter {
                it.kind.isMandatoryLike &&
                    it.status == ApprovalDecisionStatus.PENDING
            }
            .minByOrNull { it.stage ?: Int.MAX_VALUE }
            ?: return false
        val openSlot = current.userId == OPEN_SLOT_USER_ID
        if (!openSlot) return current.userId.toString() == uid
        val stageOrgId = current.orgSlug
            ?.let { OrgSlug.fromApi(it) }
            ?.let { OrgCatalog.bySlug[it] }
        return stageOrgId != null && canApproveProcurement(stageOrgId)
    }

    /** Sentinel used when API omits `user_id` on an open-slot reviewer chip. */
    val OPEN_SLOT_USER_ID: UUID = UUID(0L, 0L)

    fun User.canReviewPoster(orgId: String): Boolean =
        can(Perm.POSTER_REVIEW, orgId)

    fun User.isOrgAdmin(slug: OrgSlug): Boolean =
        membershipsFor(slug).any { it.role.equals("admin", ignoreCase = true) }

    /** Assigned work list — desk members only. Admins use Hub / vertical desks. */
    fun User.needsWork(): Boolean =
        memberships.any { it.role.equals("member", ignoreCase = true) }

    fun User.needsUsers(): Boolean = canStaffWriteAnywhere()

    fun User.needsStay(): Boolean = hasVertical(OrgSlug.Accommodation)

    /**
     * Hub is venues (hall / food / design / sponsor / PR desks).
     * Venue **admins** manage places; members use Work instead.
     */
    fun User.needsHub(): Boolean =
        isSuper() ||
            isGeneral() ||
            listOf(OrgSlug.Hall, OrgSlug.Food, OrgSlug.Pr, OrgSlug.Design, OrgSlug.Sponsor)
                .any { isOrgAdmin(it) }

    /** Any desk membership can propose / track spend — not only finance vertical. */
    fun User.needsFinance(): Boolean =
        isSuper() || isGeneral() || memberships.isNotEmpty()

    /**
     * Members land on Work + Finance. Org admins get Hub / vertical desks
     * (and Finance). Guests get an empty list (guest home).
     */
    fun User.visibleMainTabs(): List<MainTab> {
        if (isGuest()) return emptyList()
        val tabs = linkedSetOf<MainTab>()
        if (needsWork()) tabs += MainTab.Work
        if (needsHub()) tabs += MainTab.Hub
        if (needsUsers()) tabs += MainTab.Registrations
        for ((slug, tab) in tabBySlug) {
            val show = if (tab == MainTab.Finance) needsFinance() else hasVertical(slug)
            if (show) tabs += tab
        }
        return tabs.toList()
    }
}
