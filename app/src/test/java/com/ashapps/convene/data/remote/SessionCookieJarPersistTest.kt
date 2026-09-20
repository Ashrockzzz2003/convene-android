package com.ashapps.convene.data.remote

import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionCookieJarPersistTest {

    @Test
    fun sessionCookie_survivesNewJarInstance() {
        val persist = RecordingCookiePersist()
        val url = "http://10.0.2.2:8080/api/v1/auth/login".toHttpUrl()
        val cookie = Cookie.Builder()
            .name(SessionCookieJar.SESSION_COOKIE)
            .value("token-abc")
            .domain("10.0.2.2")
            .hostOnlyDomain("10.0.2.2")
            .path("/")
            .expiresAt(System.currentTimeMillis() + 86_400_000L)
            .secure()
            .httpOnly()
            .build()

        val first = SessionCookieJar(allowSecureOverHttp = true, persist = persist)
        first.saveFromResponse(url, listOf(cookie))
        assertTrue(first.hasSessionCookie())
        assertEquals(1, persist.read().size)

        val second = SessionCookieJar(allowSecureOverHttp = true, persist = persist)
        assertTrue(second.hasSessionCookie())
        val loaded = second.loadForRequest(url)
        assertEquals(1, loaded.size)
        assertEquals("token-abc", loaded.single().value)
    }

    @Test
    fun clear_wipesPersist() {
        val persist = RecordingCookiePersist()
        val url = "http://10.0.2.2:8080/api/v1/auth/login".toHttpUrl()
        val cookie = Cookie.Builder()
            .name(SessionCookieJar.SESSION_COOKIE)
            .value("token-abc")
            .hostOnlyDomain("10.0.2.2")
            .path("/")
            .expiresAt(System.currentTimeMillis() + 86_400_000L)
            .build()

        val jar = SessionCookieJar(persist = persist)
        jar.saveFromResponse(url, listOf(cookie))
        jar.clear()
        assertFalse(jar.hasSessionCookie())
        assertTrue(persist.read().isEmpty())

        val reloaded = SessionCookieJar(persist = persist)
        assertFalse(reloaded.hasSessionCookie())
    }

    private class RecordingCookiePersist : CookiePersist {
        private var cookies: List<PersistedCookie> = emptyList()
        override fun read(): List<PersistedCookie> = cookies
        override fun write(cookies: List<PersistedCookie>) {
            this.cookies = cookies
        }
        override fun clear() {
            cookies = emptyList()
        }
    }
}
