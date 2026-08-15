package com.omfgtv.docs.data.cache

import com.omfgtv.docs.data.api.DocumentDto
import com.omfgtv.docs.data.db.DocumentEntity
import com.omfgtv.docs.data.db.DocumentFileEntity
import java.io.File

object DocumentMapper {
    fun toEntities(remote: List<DocumentDto>, existingFiles: Map<String, DocumentFileEntity>): Pair<List<DocumentEntity>, List<DocumentFileEntity>> {
        val documents = remote.map {
            DocumentEntity(
                id = it.id,
                title = it.title,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
            )
        }
        val files = remote.flatMap { document ->
            document.files.map { file ->
                val previous = existingFiles[file.id]
                DocumentFileEntity(
                    id = file.id,
                    documentId = document.id,
                    originalFilename = file.originalFilename,
                    contentType = file.contentType,
                    sizeBytes = file.sizeBytes,
                    sortOrder = file.sortOrder,
                    localPath = previous?.localPath?.takeIf { path -> File(path).exists() },
                )
            }
        }
        return documents to files
    }

    fun idsToDelete(localIds: Set<String>, remoteIds: Set<String>): Set<String> {
        return localIds - remoteIds
    }
}
