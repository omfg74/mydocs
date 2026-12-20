package com.omfgtv.docs.data.repo

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.omfgtv.docs.data.api.DocsApi
import com.omfgtv.docs.data.cache.DocumentMapper
import com.omfgtv.docs.data.cache.FileStore
import com.omfgtv.docs.data.db.DocumentDao
import com.omfgtv.docs.data.db.DocumentEntity
import com.omfgtv.docs.data.db.DocumentFileEntity
import com.omfgtv.docs.data.db.DocumentWithFiles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.File

class DocumentRepository(
    private val api: DocsApi,
    private val documentDao: DocumentDao,
    private val fileStore: FileStore,
    private val gson: Gson,
    private val context: Context,
) {
    fun observeDocuments(query: String): Flow<List<DocumentWithFiles>> {
        val source = if (query.isBlank()) {
            documentDao.observeDocuments()
        } else {
            documentDao.observeDocuments(query)
        }
        return source.map { items -> items.map(::sorted) }
    }

    fun observeDocument(id: String): Flow<DocumentWithFiles?> {
        return documentDao.observeDocument(id).map { item -> item?.let(::sorted) }
    }

    private fun sorted(item: DocumentWithFiles): DocumentWithFiles {
        return item.copy(files = item.files.sortedBy { it.sortOrder })
    }

    suspend fun refresh() {
        try {
            val remote = buildList {
                var page = 0
                while (true) {
                    val result = api.listDocuments(query = null, page = page, size = 100)
                    addAll(result.content)
                    page += 1
                    if (page >= result.totalPages) {
                        break
                    }
                }
            }
            val existing = remote.flatMap { it.files }
                .mapNotNull { documentDao.getFile(it.id) }
                .associateBy { it.id }
            val (documents, files) = DocumentMapper.toEntities(remote, existing)
            val removed = DocumentMapper.idsToDelete(documentDao.getDocumentIds().toSet(), documents.map { it.id }.toSet())
            documentDao.replaceAll(documents, files)
            removed.forEach(fileStore::deleteDocument)
        } catch (ex: HttpException) {
            throw mapError(ex, gson)
        }
    }

    suspend fun upload(title: String, uris: List<Uri>): DocumentEntity {
        val parts = uris.mapIndexed { index, uri ->
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw RuntimeException("Не удалось прочитать файл")
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file-$index"
            val mediaType = (context.contentResolver.getType(uri) ?: "application/octet-stream").toMediaType()
            MultipartBody.Part.createFormData(
                "files",
                name,
                bytes.toRequestBody(mediaType),
            )
        }
        return try {
            val created = api.createDocument(title.toRequestBody("text/plain".toMediaType()), parts)
            val (documents, files) = DocumentMapper.toEntities(listOf(created), emptyMap())
            documentDao.upsertDocuments(documents)
            documentDao.upsertFiles(files)
            created.files.forEachIndexed { index, file ->
                val uri = uris.getOrNull(index) ?: return@forEachIndexed
                val extension = file.originalFilename.substringAfterLast('.', "bin")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val saved = fileStore.save(created.id, file.id, extension, input)
                    documentDao.setLocalPath(file.id, saved.absolutePath)
                }
            }
            documents.first()
        } catch (ex: HttpException) {
            throw mapError(ex, gson)
        }
    }

    suspend fun ensureFile(file: DocumentFileEntity): File {
        file.localPath?.let { path ->
            val local = File(path)
            if (local.exists()) {
                return local
            }
        }
        val extension = file.originalFilename.substringAfterLast('.', "bin")
        return try {
            val body = api.downloadFile(file.documentId, file.id)
            body.byteStream().use { input ->
                val saved = fileStore.save(file.documentId, file.id, extension, input)
                documentDao.setLocalPath(file.id, saved.absolutePath)
                saved
            }
        } catch (ex: HttpException) {
            throw mapError(ex, gson)
        }
    }

    suspend fun delete(documentId: String) {
        try {
            api.deleteDocument(documentId)
        } catch (ex: HttpException) {
            throw mapError(ex, gson)
        }
        documentDao.deleteDocument(documentId)
        fileStore.deleteDocument(documentId)
    }

    suspend fun shareFiles(files: List<DocumentFileEntity>): List<File> {
        fileStore.clearShare()
        return files.map { ensureFile(it) }.map(fileStore::copyToShare)
    }
}
