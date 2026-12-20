package com.omfgtv.docs.data.repo

import com.google.gson.Gson
import com.omfgtv.docs.data.api.ApiErrorBody
import com.omfgtv.docs.data.api.AuthRequest
import com.omfgtv.docs.data.api.DocsApi
import com.omfgtv.docs.data.api.PersistentCookieJar
import com.omfgtv.docs.data.api.UserDto
import com.omfgtv.docs.data.cache.FileStore
import com.omfgtv.docs.data.db.DocumentDao
import retrofit2.HttpException

class AuthRepository(
    private val api: DocsApi,
    private val cookieJar: PersistentCookieJar,
    private val documentDao: DocumentDao,
    private val fileStore: FileStore,
    private val gson: Gson,
) {
    suspend fun ensureCsrf() {
        api.csrf()
    }

    suspend fun registrationOpen(): Boolean {
        return try {
            api.registration().open
        } catch (_: Exception) {
            false
        }
    }

    suspend fun me(): UserDto? {
        return try {
            ensureCsrf()
            api.me()
        } catch (ex: HttpException) {
            if (ex.code() == 401) null else throw mapError(ex, gson)
        }
    }

    suspend fun register(email: String, password: String): UserDto {
        ensureCsrf()
        return try {
            api.register(AuthRequest(email.trim(), password))
        } catch (ex: HttpException) {
            throw mapError(ex, gson)
        }
    }

    suspend fun login(email: String, password: String): UserDto {
        ensureCsrf()
        return try {
            api.login(AuthRequest(email.trim(), password))
        } catch (ex: HttpException) {
            throw mapError(ex, gson)
        }
    }

    suspend fun logout() {
        try {
            api.logout()
        } finally {
            clearLocal()
        }
    }

    suspend fun clearLocal() {
        cookieJar.clear()
        documentDao.deleteAll()
        fileStore.deleteAll()
    }
}

fun mapError(ex: HttpException, gson: Gson): RuntimeException {
    val body = ex.response()?.errorBody()?.string()
    val parsed = body?.let {
        runCatching { gson.fromJson(it, ApiErrorBody::class.java) }.getOrNull()
    }
    return RuntimeException(parsed?.message ?: "Ошибка ${ex.code()}")
}
