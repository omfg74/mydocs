package com.omfgtv.docs.data.db

import androidx.room.Embedded
import androidx.room.Relation

data class DocumentWithFiles(
    @Embedded val document: DocumentEntity,
    @Relation(parentColumn = "id", entityColumn = "documentId")
    val files: List<DocumentFileEntity>,
)
