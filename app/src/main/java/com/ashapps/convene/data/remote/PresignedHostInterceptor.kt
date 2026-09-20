package com.ashapps.convene.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Emulator bridge for RustFS/S3 presigned GETs.
 *
 * Rewrites `localhost` / `127.0.0.1` → `10.0.2.2` for the TCP connection while
 * sending the original `Host` header so AWS SigV4 (`SignedHeaders=host`) still
 * validates.
 */
object PresignedHostInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val host = request.url.host
        if (host != "localhost" && host != "127.0.0.1") {
            return chain.proceed(request)
        }
        val port = request.url.port
        val signedHost = if (port != -1) "$host:$port" else host
        val rewrittenUrl = request.url.newBuilder()
            .host("10.0.2.2")
            .build()
        return chain.proceed(
            request.newBuilder()
                .url(rewrittenUrl)
                .header("Host", signedHost)
                .build(),
        )
    }
}
