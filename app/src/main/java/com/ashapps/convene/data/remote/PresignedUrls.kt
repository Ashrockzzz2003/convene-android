package com.ashapps.convene.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.time.Instant

/**
 * Emulator-reachable form of a RustFS presigned URL.
 *
 * AWS SigV4 signs the `Host` header. Rewriting `localhost` → `10.0.2.2` for the
 * emulator must keep sending `Host: localhost[:port]` or RustFS returns 403.
 */
data class EmulatorPresignedUrl(
    val url: String,
    /** When non-null, Coil/OkHttp must send this Host header (signature host). */
    val signedHostHeader: String? = null,
)

/** Rewrite RustFS/local hosts so the Android emulator can fetch presigned URLs. */
fun rewritePresignedHost(url: String?): String? = preparePresignedUrl(url)?.url

fun preparePresignedUrl(url: String?): EmulatorPresignedUrl? {
    if (url.isNullOrBlank()) return null
    val uri = runCatching { URI(url) }.getOrNull() ?: return EmulatorPresignedUrl(url)
    val host = uri.host ?: return EmulatorPresignedUrl(url)
    if (host != "localhost" && host != "127.0.0.1") {
        return EmulatorPresignedUrl(url)
    }
    val port = uri.port
    val signedHost = if (port != -1) "$host:$port" else host
    val rewritten = url
        .replace("://localhost", "://10.0.2.2")
        .replace("://127.0.0.1", "://10.0.2.2")
    return EmulatorPresignedUrl(url = rewritten, signedHostHeader = signedHost)
}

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

/** Open a rewritten presigned URL in an external viewer via chooser. */
fun openPresignedInOtherApp(context: Context, url: String, mimeType: String): Boolean {
    val prepared = preparePresignedUrl(url) ?: return false
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(Uri.parse(prepared.url), mimeType)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return runCatching {
        context.startActivity(Intent.createChooser(intent, "Open with"))
        true
    }.getOrDefault(false)
}
