package com.ashapps.convene.data.remote

import com.ashapps.convene.access.AccessRules.OrgSlug
import com.ashapps.convene.data.model.Vertical
import com.ashapps.convene.data.model.VenueType

/** Seeded vertical org UUIDs from venue-api handoff. */
object OrgCatalog {
    val bySlug: Map<OrgSlug, String> = mapOf(
        OrgSlug.Hall to "0198c2d1-0000-7000-8000-000000000001",
        OrgSlug.Transport to "0198c2d1-0000-7000-8000-000000000002",
        OrgSlug.Accommodation to "0198c2d1-0000-7000-8000-000000000003",
        OrgSlug.Pr to "0198c2d1-0000-7000-8000-000000000004",
        OrgSlug.Design to "0198c2d1-0000-7000-8000-000000000005",
        OrgSlug.Finance to "0198c2d1-0000-7000-8000-000000000006",
        OrgSlug.Food to "0198c2d1-0000-7000-8000-000000000007",
        OrgSlug.Sponsor to "0198c2d1-0000-7000-8000-000000000008",
    )

    val byOrgId: Map<String, OrgSlug> = bySlug.entries.associate { (slug, id) -> id to slug }

    fun venueTypeForOrgId(orgId: String): VenueType = when (byOrgId[orgId]) {
        OrgSlug.Hall -> VenueType.HALL
        OrgSlug.Pr -> VenueType.PR
        OrgSlug.Food -> VenueType.FOOD
        OrgSlug.Sponsor -> VenueType.SPONSOR
        OrgSlug.Design -> VenueType.PR // closest existing type
        else -> VenueType.HALL
    }

    /** Orgs that own venue catalog rows in Hub. */
    val venueVerticals: Set<OrgSlug> = setOf(
        OrgSlug.Hall,
        OrgSlug.Food,
        OrgSlug.Pr,
        OrgSlug.Design,
        OrgSlug.Sponsor,
    )

    fun deskLabel(orgId: String?): String = when (byOrgId[orgId]) {
        OrgSlug.Hall -> "Hall"
        OrgSlug.Transport -> "Transport"
        OrgSlug.Accommodation -> "Stay"
        OrgSlug.Pr, OrgSlug.Design -> "Design"
        OrgSlug.Finance -> "Finance"
        OrgSlug.Food -> "Food"
        OrgSlug.Sponsor -> "Sponsor"
        null -> "—"
    }

    fun orgIdFor(vertical: Vertical): String? = vertical.toOrgSlug()?.let { bySlug[it] }

    fun orgIdForVenueType(type: VenueType): String = when (type) {
        VenueType.HALL -> bySlug.getValue(OrgSlug.Hall)
        VenueType.PR -> bySlug.getValue(OrgSlug.Pr)
        VenueType.FOOD -> bySlug.getValue(OrgSlug.Food)
        VenueType.SPONSOR -> bySlug.getValue(OrgSlug.Sponsor)
    }
}
