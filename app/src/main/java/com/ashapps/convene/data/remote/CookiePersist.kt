package com.ashapps.convene.data.remote

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Cookie

@Serializable
data class PersistedCookie(
    val host: String,
    val name: String,
    val value: String,
    val expiresAt: Long,
    val domain: String,
    val path: String,
    val secure: Boolean,
    val httpOnly: Boolean,
    val hostOnly: Boolean,
)

interface CookiePersist {
    fun read(): List<PersistedCookie>
    fun write(cookies: List<PersistedCookie>)
    fun clear()
}

/** No-op store for unit tests / MockWebServer. */
object InMemoryCookiePersist : CookiePersist {
    override fun read(): List<PersistedCookie> = emptyList()
    override fun write(cookies: List<PersistedCookie>) = Unit
    override fun clear() = Unit
}

@Singleton
class PrefsCookiePersist @Inject constructor(
    @ApplicationContext context: Context,
) : CookiePersist {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun read(): List<PersistedCookie> {
        val raw = prefs.getString(KEY_COOKIES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<PersistedCookie>>(raw) }
            .getOrDefault(emptyList())
    }

    override fun write(cookies: List<PersistedCookie>) {
        prefs.edit()
            .putString(KEY_COOKIES, json.encodeToString(cookies))
            .apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY_COOKIES).apply()
    }

    companion object {
        private const val PREFS_NAME = "convene_session_cookies"
        private const val KEY_COOKIES = "cookies"
    }
}

fun Cookie.toPersisted(host: String) = PersistedCookie(
    host = host,
    name = name,
    value = value,
    expiresAt = expiresAt,
    domain = domain,
    path = path,
    secure = secure,
    httpOnly = httpOnly,
    hostOnly = hostOnly,
)

fun PersistedCookie.toOkHttpCookie(): Cookie {
    val builder = Cookie.Builder()
        .name(name)
        .value(value)
        .expiresAt(expiresAt)
        .path(path)
    if (hostOnly) {
        builder.hostOnlyDomain(domain)
    } else {
        builder.domain(domain.removePrefix("."))
    }
    if (secure) builder.secure()
    if (httpOnly) builder.httpOnly()
    return builder.build()
}
