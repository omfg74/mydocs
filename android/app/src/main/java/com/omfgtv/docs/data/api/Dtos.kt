package com.omfgtv.docs.data.api

data class UserDto(
    val id: String,
    val email: String,
)

data class AuthRequest(
    val email: String,
    val password: String,
)

data class RegistrationStatusDto(
    val open: Boolean,
)

data class DocumentFileDto(
    val id: String,
    val originalFilename: String,
    val contentType: String,
    val sizeBytes: Long,
    val sortOrder: Int,
    val createdAt: String,
)

data class DocumentDto(
    val id: String,
    val title: String,
    val createdAt: String,
    val updatedAt: String,
    val files: List<DocumentFileDto>,
)

data class DocumentPageDto(
    val content: List<DocumentDto>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)

data class ApiErrorBody(
    val code: String?,
    val message: String?,
)
