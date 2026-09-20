package com.ashapps.convene.data.remote

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap

/**
 * Cookie jar that also sends Secure cookies over cleartext HTTP when
 * [allowSecureOverHttp] is true (local / MockWebServer / emulator).
 *
 * When a [CookiePersist] is provided, cookies (including `convene_session`) survive
 * process death so [com.ashapps.convene.di.ConveneSession.restoreSession] can call `/auth/me`.
 */
class SessionCookieJar(
    private val allowSecureOverHttp: Boolean = true,
    private val persist: CookiePersist = InMemoryCookiePersist,
) : CookieJar {
    private val store = ConcurrentHashMap<String, ConcurrentHashMap<String, Cookie>>()

    init {
        loadFromPersist()
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val hostCookies = store.getOrPut(url.host) { ConcurrentHashMap() }
        for (cookie in cookies) {
            if (cookie.expiresAt < System.currentTimeMillis()) {
                hostCookies.remove(cookie.name)
            } else {
                hostCookies[cookie.name] = cookie
            }
        }
        flush()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val hostCookies = store[url.host] ?: return emptyList()
        val now = System.currentTimeMillis()
        val matched = mutableListOf<Cookie>()
        val iterator = hostCookies.entries.iterator()
        var removed = false
        while (iterator.hasNext()) {
            val (name, cookie) = iterator.next()
            if (cookie.expiresAt < now) {
                iterator.remove()
                removed = true
                continue
            }
            if (cookie.matches(url)) {
                matched += cookie
            } else if (allowSecureOverHttp && cookie.secure && url.isHttps.not() &&
                cookieMatchesIgnoringSecure(cookie, url)
            ) {
                matched += cookie
            }
        }
        if (removed) flush()
        return matched
    }

    fun clear() {
        store.clear()
        persist.clear()
    }

    fun hasSessionCookie(): Boolean =
        store.values.any { host -> host.containsKey(SESSION_COOKIE) }

    private fun loadFromPersist() {
        val now = System.currentTimeMillis()
        for (entry in persist.read()) {
            if (entry.expiresAt < now) continue
            val cookie = runCatching { entry.toOkHttpCookie() }.getOrNull() ?: continue
            store.getOrPut(entry.host) { ConcurrentHashMap() }[cookie.name] = cookie
        }
    }

    private fun flush() {
        val snapshot = store.flatMap { (host, cookies) ->
            cookies.values.map { it.toPersisted(host) }
        }
        persist.write(snapshot)
    }

    companion object {
        const val SESSION_COOKIE = "convene_session"

        private fun cookieMatchesIgnoringSecure(cookie: Cookie, url: HttpUrl): Boolean {
            if (!domainMatch(cookie.domain, url.host)) return false
            val path = cookie.path
            if (!url.encodedPath.startsWith(path)) return false
            return true
        }

        private fun domainMatch(cookieDomain: String, host: String): Boolean {
            val domain = cookieDomain.removePrefix(".")
            return host == domain || host.endsWith(".$domain")
        }
    }
}
