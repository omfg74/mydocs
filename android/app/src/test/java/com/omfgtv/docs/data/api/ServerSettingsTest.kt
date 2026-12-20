package com.omfgtv.docs.data.api

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ServerSettingsTest {
    @Test
    fun normalizesHostPortAndScheme() {
        assertEquals("http://192.168.1.20:8080/", ServerSettings.normalize("192.168.1.20:8080"))
        assertEquals("https://docs.example.com/", ServerSettings.normalize("https://docs.example.com"))
        assertEquals("https://docs.example.com/", ServerSettings.normalize("docs.example.com"))
        assertEquals("http://10.0.2.2:18080/", ServerSettings.normalize("http://10.0.2.2:18080/"))
    }

    @Test
    fun rejectsPublicHttpUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            ServerSettings.normalize("http://docs.example.com")
        }
    }

    @Test
    fun rejectsBlankUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            ServerSettings.normalize("   ")
        }
    }
}

class BaseUrlInterceptorTest {
    @Test
    fun rewritesHostPortAndKeepsApiPath() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody("ok"))
        server.start()
        try {
            val client = OkHttpClient.Builder()
                .addInterceptor(BaseUrlInterceptor { server.url("/") })
                .build()
            client.newCall(
                Request.Builder().url("http://docs.invalid/api/v1/auth/me").build(),
            ).execute().close()
            val recorded = server.takeRequest()
            assertEquals("/api/v1/auth/me", recorded.path)
        } finally {
            server.shutdown()
        }
    }
}
