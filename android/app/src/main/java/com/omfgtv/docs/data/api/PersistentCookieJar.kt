package com.omfgtv.docs.data.api

import android.content.SharedPreferences
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

class PersistentCookieJar(
    private val preferences: SharedPreferences,
) : CookieJar {
    private val lock = Any()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        synchronized(lock) {
            val stored = loadAll().toMutableMap()
            cookies.forEach { cookie ->
                stored[cookie.name] = cookie.toString()
            }
            preferences.edit()
                .putStringSet(KEY, stored.values.toSet())
                .apply()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val valid = loadAll().values.mapNotNull { Cookie.parse(url, it) }
                .filter { it.expiresAt >= now }
            preferences.edit().putStringSet(KEY, valid.map { it.toString() }.toSet()).apply()
            return valid.filter { it.matches(url) }
        }
    }

    fun csrfToken(url: HttpUrl): String? {
        return loadForRequest(url).firstOrNull { it.name == "XSRF-TOKEN" }?.value
    }

    fun clear() {
        synchronized(lock) {
            preferences.edit().remove(KEY).apply()
        }
    }

    private fun loadAll(): Map<String, String> {
        val values = preferences.getStringSet(KEY, emptySet()).orEmpty()
        return values.mapNotNull { raw ->
            val name = raw.substringBefore('=')
            if (name.isBlank()) null else name to raw
        }.toMap()
    }

    companion object {
        private const val KEY = "cookies"
    }
}
