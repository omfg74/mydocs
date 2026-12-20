package com.omfgtv.docs.data.api

import android.content.Context
import com.omfgtv.docs.BuildConfig
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class ServerSettings(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun currentUrl(): String {
        return prefs.getString(KEY, null)?.takeIf { it.isNotBlank() } ?: defaultUrl()
    }

    fun save(raw: String): String {
        val normalized = normalize(raw)
        prefs.edit().putString(KEY, normalized).apply()
        return normalized
    }

    fun httpUrl(): HttpUrl {
        return currentUrl().toHttpUrlOrNull() ?: defaultUrl().toHttpUrl()
    }

    companion object {
        private const val PREFS = "docs-settings"
        private const val KEY = "baseUrl"

        fun defaultUrl(): String = normalize(BuildConfig.BASE_URL)

        fun defaultScheme(rawHost: String): String {
            val host = rawHost.substringBefore('/').substringBefore(':').lowercase()
            val local = host == "localhost" ||
                host == "10.0.2.2" ||
                host.endsWith(".local") ||
                host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}"""))
            return if (local) "http" else "https"
        }

        fun normalize(raw: String): String {
            var value = raw.trim()
            require(value.isNotEmpty()) { "Укажите адрес сервера" }
            if (!value.startsWith("http://", ignoreCase = true) &&
                !value.startsWith("https://", ignoreCase = true)
            ) {
                value = defaultScheme(value) + "://" + value
            }
            val parsed = value.toHttpUrlOrNull()
                ?: throw IllegalArgumentException("Некорректный адрес сервера")
            require(parsed.host.isNotBlank()) { "Некорректный адрес сервера" }
            val path = parsed.encodedPath.ifBlank { "/" }
            val withSlash = if (path.endsWith("/")) path else "$path/"
            return parsed.newBuilder().encodedPath(withSlash).build().toString()
        }
    }
}
