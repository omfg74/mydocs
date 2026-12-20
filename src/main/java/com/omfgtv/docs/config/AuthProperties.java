package com.omfgtv.docs.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "docs.auth")
public record AuthProperties(
		boolean registrationEnabled,
		int passwordMinLength,
		int maxFailedLogins,
		int maxFailedPerIp,
		Duration loginWindow
) {
}
