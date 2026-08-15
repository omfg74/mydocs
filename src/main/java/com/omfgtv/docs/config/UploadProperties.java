package com.omfgtv.docs.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "docs.upload")
public record UploadProperties(
		long maxFileSizeBytes,
		int maxFilesPerDocument
) {
}
