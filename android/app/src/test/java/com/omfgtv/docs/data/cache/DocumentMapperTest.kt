package com.omfgtv.docs.data.cache

import com.omfgtv.docs.data.api.DocumentDto
import com.omfgtv.docs.data.api.DocumentFileDto
import com.omfgtv.docs.data.db.DocumentFileEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentMapperTest {
    @Test
    fun keepsLocalPathAndFindsDeletedIds() {
        val remote = listOf(
            DocumentDto(
                id = "doc-1",
                title = "Passport",
                createdAt = "2026-01-01T00:00:00Z",
                updatedAt = "2026-01-01T00:00:00Z",
                files = listOf(
                    DocumentFileDto("file-1", "page.jpg", "image/jpeg", 10, 0, "2026-01-01T00:00:00Z"),
                ),
            ),
        )
        val existing = mapOf(
            "file-1" to DocumentFileEntity("file-1", "doc-1", "page.jpg", "image/jpeg", 10, 0, "/tmp/missing-file"),
        )
        val (documents, files) = DocumentMapper.toEntities(remote, existing)
        assertEquals("Passport", documents.single().title)
        assertNull(files.single().localPath)
        assertEquals(setOf("old"), DocumentMapper.idsToDelete(setOf("doc-1", "old"), setOf("doc-1")))
        assertTrue(DocumentMapper.idsToDelete(setOf("doc-1"), setOf("doc-1")).isEmpty())
    }
}
