package com.ashapps.convene.data.model

data class OrgMembership(
    val orgId: String,
    val orgSlug: String,
    val role: String, // "admin" | "member"
)

data class User(
    val id: String = java.util.UUID.randomUUID().toString(),
    val email: String,
    val displayName: String? = null,
    val isPlatformAdministrator: Boolean = false,
    val isGeneralAdmin: Boolean = false,
    val memberships: List<OrgMembership> = emptyList(),
) {
    val resolvedDisplayName: String
        get() = displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
}
