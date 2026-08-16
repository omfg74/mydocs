package com.omfgtv.docs.data.api

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

class BaseUrlInterceptor(
    private val urlProvider: () -> HttpUrl,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val configured = urlProvider()
        val basePath = configured.encodedPath.trimEnd('/')
        val requestPath = original.url.encodedPath
        val combinedPath = if (basePath.isEmpty() || requestPath.startsWith(basePath)) {
            requestPath
        } else {
            "$basePath$requestPath"
        }
        val rewritten = original.url.newBuilder()
            .scheme(configured.scheme)
            .host(configured.host)
            .port(configured.port)
            .encodedPath(combinedPath)
            .build()
        return chain.proceed(original.newBuilder().url(rewritten).build())
    }
}
