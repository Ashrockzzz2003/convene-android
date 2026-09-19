package com.ashapps.convene.data.model

data class User(
    val id: String = java.util.UUID.randomUUID().toString(),
    val email: String,
    val displayName: String? = null,
) {
    val resolvedDisplayName: String
        get() = displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
}
