package com.omfgtv.docs.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Transaction
    @Query("SELECT * FROM documents ORDER BY createdAt DESC")
    fun observeDocuments(): Flow<List<DocumentWithFiles>>

    @Transaction
    @Query("SELECT * FROM documents WHERE title LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun observeDocuments(query: String): Flow<List<DocumentWithFiles>>

    @Transaction
    @Query("SELECT * FROM documents WHERE id = :id")
    fun observeDocument(id: String): Flow<DocumentWithFiles?>

    @Query("SELECT * FROM document_files WHERE documentId = :documentId ORDER BY sortOrder")
    suspend fun getFiles(documentId: String): List<DocumentFileEntity>

    @Query("SELECT * FROM document_files WHERE id = :fileId")
    suspend fun getFile(fileId: String): DocumentFileEntity?

    @Query("SELECT id FROM documents")
    suspend fun getDocumentIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocuments(documents: List<DocumentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFiles(files: List<DocumentFileEntity>)

    @Query("DELETE FROM documents WHERE id NOT IN (:ids)")
    suspend fun deleteMissing(ids: List<String>)

    @Query("DELETE FROM documents")
    suspend fun deleteAll()

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocument(id: String)

    @Query("UPDATE document_files SET localPath = :path WHERE id = :fileId")
    suspend fun setLocalPath(fileId: String, path: String)

    @Query("DELETE FROM document_files WHERE id NOT IN (:ids)")
    suspend fun deleteMissingFiles(ids: List<String>)

    @Query("DELETE FROM document_files")
    suspend fun deleteAllFiles()

    @Transaction
    suspend fun replaceAll(documents: List<DocumentEntity>, files: List<DocumentFileEntity>) {
        val ids = documents.map { it.id }
        if (ids.isEmpty()) {
            deleteAll()
        } else {
            deleteMissing(ids)
            upsertDocuments(documents)
            if (files.isEmpty()) {
                deleteAllFiles()
            } else {
                deleteMissingFiles(files.map { it.id })
                upsertFiles(files)
            }
        }
    }
}
