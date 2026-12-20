package com.omfgtv.docs.document;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.omfgtv.docs.auth.User;
import com.omfgtv.docs.auth.UserRepository;
import com.omfgtv.docs.common.ApiException;
import com.omfgtv.docs.common.ErrorCode;
import com.omfgtv.docs.config.UploadProperties;
import com.omfgtv.docs.storage.FileTypeDetector;
import com.omfgtv.docs.storage.StorageService;

@Service
public class DocumentService {

	private final DocumentRepository documentRepository;
	private final UserRepository userRepository;
	private final StorageService storageService;
	private final UploadProperties uploadProperties;

	public DocumentService(
			DocumentRepository documentRepository,
			UserRepository userRepository,
			StorageService storageService,
			UploadProperties uploadProperties
	) {
		this.documentRepository = documentRepository;
		this.userRepository = userRepository;
		this.storageService = storageService;
		this.uploadProperties = uploadProperties;
	}

	@Transactional(readOnly = true)
	public DocumentDtos.DocumentPageResponse list(UUID userId, String query, int page, int size) {
		int safePage = Math.max(page, 0);
		int safeSize = Math.min(Math.max(size, 1), 100);
		Page<Document> result = documentRepository.search(
				userId,
				query == null ? "" : query.trim(),
				PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
		List<UUID> ids = result.getContent().stream().map(Document::getId).toList();
		List<Document> withFiles = ids.isEmpty() ? List.of() : documentRepository.findWithFilesByIdInAndUser_Id(ids, userId);
		List<DocumentDtos.DocumentResponse> content = result.getContent().stream()
				.map(document -> withFiles.stream()
						.filter(item -> item.getId().equals(document.getId()))
						.findFirst()
						.orElse(document))
				.map(this::toResponse)
				.toList();
		return new DocumentDtos.DocumentPageResponse(
				content,
				result.getNumber(),
				result.getSize(),
				result.getTotalElements(),
				result.getTotalPages());
	}

	@Transactional(readOnly = true)
	public DocumentDtos.DocumentResponse get(UUID userId, UUID documentId) {
		return toResponse(requireOwned(userId, documentId));
	}

	@Transactional(readOnly = true)
	public DocumentFile getFile(UUID userId, UUID documentId, UUID fileId) {
		Document document = requireOwned(userId, documentId);
		return document.getFiles().stream()
				.filter(file -> file.getId().equals(fileId))
				.findFirst()
				.orElseThrow(() -> notFound());
	}

	public DocumentDtos.DocumentResponse create(UUID userId, String title, List<MultipartFile> files) {
		String normalizedTitle = requireTitle(title);
		List<MultipartFile> incoming = files == null ? List.of() : files.stream()
				.filter(file -> file != null && !file.isEmpty())
				.toList();
		if (incoming.isEmpty()) {
			throw new ApiException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "At least one file is required");
		}
		if (incoming.size() > uploadProperties.maxFilesPerDocument()) {
			throw new ApiException(
					ErrorCode.VALIDATION_ERROR,
					HttpStatus.BAD_REQUEST,
					"Too many files. Maximum is " + uploadProperties.maxFilesPerDocument());
		}

		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, "Authentication required"));
		UUID documentId = UUID.randomUUID();
		List<PreparedFile> prepared = new ArrayList<>();
		List<String> uploadedKeys = new ArrayList<>();
		try {
			int order = 0;
			for (MultipartFile file : incoming) {
				PreparedFile item = prepare(userId, documentId, file, order++);
				prepared.add(item);
				try {
					storageService.put(item.storageKey(), Files.readAllBytes(item.tempFile()), item.contentType());
				} catch (IOException ex) {
					throw new ApiException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read uploaded file");
				}
				uploadedKeys.add(item.storageKey());
			}
			Document saved = saveDocument(user, documentId, normalizedTitle, prepared);
			return toResponse(saved);
		} catch (RuntimeException ex) {
			storageService.deleteAllQuietly(uploadedKeys);
			throw ex;
		} finally {
			prepared.forEach(item -> deleteQuietly(item.tempFile()));
		}
	}

	protected Document saveDocument(User user, UUID documentId, String title, List<PreparedFile> prepared) {
		Document document = new Document();
		document.setId(documentId);
		document.setUser(user);
		document.setTitle(title);
		for (PreparedFile item : prepared) {
			DocumentFile file = new DocumentFile();
			file.setId(item.id());
			file.setOriginalFilename(item.originalFilename());
			file.setContentType(item.contentType());
			file.setSizeBytes(item.sizeBytes());
			file.setStorageKey(item.storageKey());
			file.setSortOrder(item.sortOrder());
			document.addFile(file);
		}
		return documentRepository.save(document);
	}

	public void delete(UUID userId, UUID documentId) {
		Document document = requireOwned(userId, documentId);
		List<String> keys = document.getFiles().stream().map(DocumentFile::getStorageKey).toList();
		storageService.deleteAll(keys);
		documentRepository.delete(document);
	}

	private PreparedFile prepare(UUID userId, UUID documentId, MultipartFile file, int sortOrder) {
		long size = file.getSize();
		if (size <= 0) {
			throw new ApiException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Empty files are not allowed");
		}
		if (size > uploadProperties.maxFileSizeBytes()) {
			throw new ApiException(ErrorCode.PAYLOAD_TOO_LARGE, HttpStatus.PAYLOAD_TOO_LARGE, "File is too large");
		}
		Path tempFile;
		try {
			tempFile = Files.createTempFile("docs-upload-", ".bin");
			file.transferTo(tempFile);
			size = Files.size(tempFile);
		} catch (Exception ex) {
			throw new ApiException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read uploaded file");
		}
		if (size <= 0) {
			deleteQuietly(tempFile);
			throw new ApiException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Empty files are not allowed");
		}
		if (size > uploadProperties.maxFileSizeBytes()) {
			deleteQuietly(tempFile);
			throw new ApiException(ErrorCode.PAYLOAD_TOO_LARGE, HttpStatus.PAYLOAD_TOO_LARGE, "File is too large");
		}
		try {
			byte[] header;
			try (InputStream input = Files.newInputStream(tempFile)) {
				header = input.readNBytes(16);
			}
			if (header.length < 12) {
				throw new ApiException(ErrorCode.UNSUPPORTED_MEDIA_TYPE, HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File is too small or invalid");
			}
			String originalFilename = sanitizeFilename(file.getOriginalFilename());
			FileTypeDetector.DetectedType type = FileTypeDetector.detect(header, originalFilename);
			UUID fileId = UUID.randomUUID();
			String storageKey = userId + "/" + documentId + "/" + fileId + "." + type.extension();
			return new PreparedFile(
					fileId,
					originalFilename,
					type.contentType(),
					storageKey,
					sortOrder,
					size,
					tempFile);
		} catch (RuntimeException ex) {
			deleteQuietly(tempFile);
			throw ex;
		} catch (IOException ex) {
			deleteQuietly(tempFile);
			throw new ApiException(ErrorCode.INTERNAL_ERROR, HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read uploaded file");
		}
	}

	private static void deleteQuietly(Path path) {
		try {
			Files.deleteIfExists(path);
		} catch (IOException ignored) {
			path.toFile().deleteOnExit();
		}
	}

	private Document requireOwned(UUID userId, UUID documentId) {
		return documentRepository.findWithFilesByIdAndUser_Id(documentId, userId)
				.orElseThrow(this::notFound);
	}

	private String requireTitle(String title) {
		if (title == null || title.isBlank()) {
			throw new ApiException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Title is required");
		}
		String normalized = title.trim();
		if (normalized.length() > 255) {
			throw new ApiException(ErrorCode.VALIDATION_ERROR, HttpStatus.BAD_REQUEST, "Title is too long");
		}
		return normalized;
	}

	private String sanitizeFilename(String originalFilename) {
		String name = originalFilename == null || originalFilename.isBlank() ? "document" : originalFilename;
		name = name.replace("\\", "/");
		int slash = name.lastIndexOf('/');
		if (slash >= 0) {
			name = name.substring(slash + 1);
		}
		name = name.replaceAll("[\\r\\n\"]", "_");
		if (name.isBlank()) {
			name = "document";
		}
		if (name.length() > 255) {
			name = name.substring(name.length() - 255);
		}
		return name;
	}

	private DocumentDtos.DocumentResponse toResponse(Document document) {
		List<DocumentDtos.DocumentFileResponse> files = document.getFiles().stream()
				.map(file -> new DocumentDtos.DocumentFileResponse(
						file.getId(),
						file.getOriginalFilename(),
						file.getContentType(),
						file.getSizeBytes(),
						file.getSortOrder(),
						file.getCreatedAt()))
				.toList();
		return new DocumentDtos.DocumentResponse(
				document.getId(),
				document.getTitle(),
				document.getCreatedAt(),
				document.getUpdatedAt(),
				files);
	}

	private ApiException notFound() {
		return new ApiException(ErrorCode.NOT_FOUND, HttpStatus.NOT_FOUND, "Document not found");
	}

	private record PreparedFile(
			UUID id,
			String originalFilename,
			String contentType,
			String storageKey,
			int sortOrder,
			long sizeBytes,
			Path tempFile
	) {
	}
}
