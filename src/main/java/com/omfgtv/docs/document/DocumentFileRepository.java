package com.omfgtv.docs.document;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentFileRepository extends JpaRepository<DocumentFile, UUID> {

	Optional<DocumentFile> findByIdAndDocument_Id(UUID id, UUID documentId);
}
