package com.omfgtv.docs.data.api

import okhttp3.Interceptor
import okhttp3.Response

class CsrfInterceptor(
    private val cookieJar: PersistentCookieJar,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val method = request.method
        if (method == "GET" || method == "HEAD" || method == "OPTIONS") {
            return chain.proceed(request)
        }
        val token = cookieJar.csrfToken(request.url) ?: return chain.proceed(request)
        return chain.proceed(
            request.newBuilder()
                .header("X-XSRF-TOKEN", token)
                .build(),
        )
    }
}
