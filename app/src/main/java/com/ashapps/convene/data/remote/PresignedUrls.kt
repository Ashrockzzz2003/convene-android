package com.ashapps.convene.data.remote

import java.time.Instant

/**
 * Helpers for RustFS/S3 presigned URLs.
 *
 * Prefer loading/opening via [PresignedHostInterceptor] (Coil OkHttp / FileProvider
 * download). Do **not** rewrite the URL string for signed fetches — SigV4 signs `host`.
 */

fun isPresignedExpired(expiresAtMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (expiresAtMillis == null) return false
    return expiresAtMillis <= nowMillis
}

fun parseExpiresAtMillis(value: String?): Long? {
    if (value.isNullOrBlank()) return null
    return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
}

fun mimeForAttachmentKind(kind: String?): String = when (kind?.uppercase()) {
    "IMAGE" -> "image/*"
    "PDF" -> "application/pdf"
    "VECTOR" -> "image/svg+xml"
    else -> "application/octet-stream"
}

/** @deprecated Prefer interceptor-based fetch; kept for unit tests of rewrite math. */
@Deprecated("Use PresignedHostInterceptor; do not rewrite signed URLs in memory")
fun rewritePresignedHost(url: String?): String? {
    if (url.isNullOrBlank()) return url
    return url
        .replace("://localhost", "://10.0.2.2")
        .replace("://127.0.0.1", "://10.0.2.2")
}

data class EmulatorPresignedUrl(
    val url: String,
    val signedHostHeader: String? = null,
)

/** Test/helper: compute rewrite + signed Host header the interceptor will use. */
fun preparePresignedUrl(url: String?): EmulatorPresignedUrl? {
    if (url.isNullOrBlank()) return null
    val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return EmulatorPresignedUrl(url)
    val host = uri.host ?: return EmulatorPresignedUrl(url)
    if (host != "localhost" && host != "127.0.0.1") {
        return EmulatorPresignedUrl(url)
    }
    val port = uri.port
    val signedHost = if (port != -1) "$host:$port" else host
    return EmulatorPresignedUrl(
        url = rewritePresignedHost(url).orEmpty(),
        signedHostHeader = signedHost,
    )
}
