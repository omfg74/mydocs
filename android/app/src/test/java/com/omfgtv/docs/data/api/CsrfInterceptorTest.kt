package com.omfgtv.docs.data.api

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class CsrfInterceptorTest {
    @Test
    fun addsCsrfHeaderFromCookieJar() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("ok"))
        server.start()
        try {
            val prefs = InMemoryPreferences()
            val jar = PersistentCookieJar(prefs)
            val url = server.url("/")
            jar.saveFromResponse(
                url,
                listOf(
                    okhttp3.Cookie.Builder()
                        .name("XSRF-TOKEN")
                        .value("token-value")
                        .domain(url.host)
                        .path("/")
                        .build(),
                ),
            )
            val client = OkHttpClient.Builder()
                .cookieJar(jar)
                .addInterceptor(CsrfInterceptor(jar))
                .build()
            val response = client.newCall(
                Request.Builder().url(url).post(ByteArray(0).toRequestBody()).build(),
            ).execute()
            assertEquals(200, response.code)
            val recorded = server.takeRequest(1, TimeUnit.SECONDS)!!
            assertEquals("token-value", recorded.getHeader("X-XSRF-TOKEN"))
        } finally {
            server.shutdown()
        }
    }
}
