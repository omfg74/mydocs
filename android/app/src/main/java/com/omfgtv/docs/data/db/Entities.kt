package com.omfgtv.docs.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: String,
    val updatedAt: String,
)

@Entity(
    tableName = "document_files",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("documentId")],
)
data class DocumentFileEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val originalFilename: String,
    val contentType: String,
    val sizeBytes: Long,
    val sortOrder: Int,
    val localPath: String?,
)
