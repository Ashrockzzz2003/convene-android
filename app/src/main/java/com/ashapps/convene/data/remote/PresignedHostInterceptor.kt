package com.ashapps.convene.data.remote

import com.ashapps.convene.BuildConfig
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Emulator bridge for local RustFS/S3 presigned GETs.
 *
 * When [BuildConfig.REWRITE_PRESIGNED_LOOPBACK] is true (local flavor), rewrites
 * `localhost` / `127.0.0.1` → `10.0.2.2` for the TCP connection while sending the
 * original `Host` header so AWS SigV4 (`SignedHeaders=host`) still validates.
 *
 * Hosted Neon Object Storage URLs are already public HTTPS — leave them alone.
 */
object PresignedHostInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(
            rewriteLoopbackPresignedRequest(
                request = chain.request(),
                rewriteLoopback = BuildConfig.REWRITE_PRESIGNED_LOOPBACK,
            ),
        )
}

/** Pure rewrite used by [PresignedHostInterceptor] (unit-testable). */
fun rewriteLoopbackPresignedRequest(
    request: Request,
    rewriteLoopback: Boolean = true,
): Request {
    if (!rewriteLoopback) return request
    val host = request.url.host
    if (host != "localhost" && host != "127.0.0.1") {
        return request
    }
    val port = request.url.port
    val signedHost = if (port != -1) "$host:$port" else host
    val rewrittenUrl = request.url.newBuilder()
        .host("10.0.2.2")
        .build()
    return request.newBuilder()
        .url(rewrittenUrl)
        .header("Host", signedHost)
        .build()
}
