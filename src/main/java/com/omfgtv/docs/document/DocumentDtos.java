package com.omfgtv.docs.document;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DocumentDtos {

	private DocumentDtos() {
	}

	public record DocumentFileResponse(
			UUID id,
			String originalFilename,
			String contentType,
			long sizeBytes,
			int sortOrder,
			Instant createdAt
	) {
	}

	public record DocumentResponse(
			UUID id,
			String title,
			Instant createdAt,
			Instant updatedAt,
			List<DocumentFileResponse> files
	) {
	}

	public record DocumentPageResponse(
			List<DocumentResponse> content,
			int page,
			int size,
			long totalElements,
			int totalPages
	) {
	}
}
