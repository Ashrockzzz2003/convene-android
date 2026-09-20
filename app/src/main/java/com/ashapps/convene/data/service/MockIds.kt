package com.ashapps.convene.data.service

import java.util.UUID

/**
 * Parses stable mock UUIDs. Prefer hex-only prefixes (0-9A-F) — letters like R/S/T
 * are not valid UUID hex and crash [UUID.fromString] at service init (post-login).
 */
internal fun uuid(value: String): UUID = try {
    UUID.fromString(value)
} catch (error: IllegalArgumentException) {
    throw IllegalArgumentException(
        "Invalid mock UUID '$value'. Use hex digits only (0-9A-F).",
        error,
    )
}
