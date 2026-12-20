package com.omfgtv.docs.data.cache

import android.content.Context
import java.io.File
import java.io.InputStream

class FileStore(context: Context) {
    private val documentsDir = File(context.filesDir, "documents")
    private val shareDir = File(context.cacheDir, "share")
    private val cameraDir = File(context.cacheDir, "camera")

    init {
        documentsDir.mkdirs()
        shareDir.mkdirs()
        cameraDir.mkdirs()
    }

    fun fileFor(documentId: String, fileId: String, extension: String): File {
        val dir = File(documentsDir, documentId).apply { mkdirs() }
        return File(dir, "$fileId.$extension")
    }

    fun save(documentId: String, fileId: String, extension: String, input: InputStream): File {
        val file = fileFor(documentId, fileId, extension)
        file.outputStream().use { output -> input.copyTo(output) }
        return file
    }

    fun deleteDocument(documentId: String) {
        File(documentsDir, documentId).deleteRecursively()
    }

    fun deleteAll() {
        documentsDir.deleteRecursively()
        documentsDir.mkdirs()
        shareDir.deleteRecursively()
        shareDir.mkdirs()
        cameraDir.deleteRecursively()
        cameraDir.mkdirs()
    }

    fun clearShare() {
        shareDir.deleteRecursively()
        shareDir.mkdirs()
    }

    fun copyToShare(source: File): File {
        shareDir.mkdirs()
        val target = File(shareDir, source.name)
        source.copyTo(target, overwrite = true)
        return target
    }

    fun createCameraFile(): File {
        cameraDir.mkdirs()
        return File(cameraDir, "capture-${System.currentTimeMillis()}.jpg")
    }
}
