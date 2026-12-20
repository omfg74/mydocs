package com.omfgtv.docs.document;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.omfgtv.docs.auth.CurrentUser;
import com.omfgtv.docs.storage.StorageService;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

	private final DocumentService documentService;
	private final StorageService storageService;

	public DocumentController(DocumentService documentService, StorageService storageService) {
		this.documentService = documentService;
		this.storageService = storageService;
	}

	@GetMapping
	public DocumentDtos.DocumentPageResponse list(
			@RequestParam(name = "q", required = false) String query,
			@RequestParam(name = "page", defaultValue = "0") int page,
			@RequestParam(name = "size", defaultValue = "20") int size
	) {
		return documentService.list(CurrentUser.requireId(), query, page, size);
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public DocumentDtos.DocumentResponse create(
			@RequestParam("title") String title,
			@RequestParam("files") List<MultipartFile> files
	) {
		return documentService.create(CurrentUser.requireId(), title, files);
	}

	@GetMapping("/{id}")
	public DocumentDtos.DocumentResponse get(@PathVariable("id") UUID id) {
		return documentService.get(CurrentUser.requireId(), id);
	}

	@GetMapping("/{id}/files/{fileId}")
	public ResponseEntity<InputStreamResource> download(
			@PathVariable("id") UUID id,
			@PathVariable("fileId") UUID fileId
	) {
		DocumentFile file = documentService.getFile(CurrentUser.requireId(), id, fileId);
		InputStream stream = storageService.get(file.getStorageKey());
		ContentDisposition disposition = ContentDisposition.inline()
				.filename(file.getOriginalFilename(), StandardCharsets.UTF_8)
				.build();
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(file.getContentType()))
				.contentLength(file.getSizeBytes())
				.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.header(HttpHeaders.CACHE_CONTROL, "no-store, private")
				.header("X-Content-Type-Options", "nosniff")
				.header("Content-Security-Policy", fileContentSecurityPolicy(file.getContentType()))
				.body(new InputStreamResource(stream));
	}

	private static String fileContentSecurityPolicy(String contentType) {
		if ("application/pdf".equals(contentType)) {
			return "default-src 'none'; frame-ancestors 'self'";
		}
		return "default-src 'none'; sandbox";
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable("id") UUID id) {
		documentService.delete(CurrentUser.requireId(), id);
	}
}
