package com.omfgtv.docs.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "docs.storage")
public record StorageProperties(
		String endpoint,
		String region,
		String accessKey,
		String secretKey,
		String bucket,
		boolean pathStyle
) {
}
