package com.omfgtv.docs.data.api

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface DocsApi {
    @GET("api/v1/auth/csrf")
    suspend fun csrf(): Response<Unit>

    @GET("api/v1/auth/registration")
    suspend fun registration(): RegistrationStatusDto

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: AuthRequest): UserDto

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: AuthRequest): UserDto

    @POST("api/v1/auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("api/v1/auth/me")
    suspend fun me(): UserDto

    @GET("api/v1/documents")
    suspend fun listDocuments(
        @Query("q") query: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 50,
    ): DocumentPageDto

    @GET("api/v1/documents/{id}")
    suspend fun getDocument(@Path("id") id: String): DocumentDto

    @Multipart
    @POST("api/v1/documents")
    suspend fun createDocument(
        @Part("title") title: RequestBody,
        @Part files: List<MultipartBody.Part>,
    ): DocumentDto

    @Streaming
    @GET("api/v1/documents/{id}/files/{fileId}")
    suspend fun downloadFile(
        @Path("id") documentId: String,
        @Path("fileId") fileId: String,
    ): ResponseBody

    @DELETE("api/v1/documents/{id}")
    suspend fun deleteDocument(@Path("id") id: String): Response<Unit>
}
