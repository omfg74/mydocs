package com.omfgtv.docs.auth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.omfgtv.docs.common.ApiException;
import com.omfgtv.docs.config.AuthProperties;

class AuthRateLimiterTest {

	@Test
	void blocksAfterConfiguredFailures() {
		AuthRateLimiter limiter = new AuthRateLimiter(
				new AuthProperties(false, 12, 3, 5, Duration.ofMinutes(15)),
				Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC));
		limiter.recordFailure("login:1");
		limiter.recordFailure("login:1");
		assertThatCode(() -> limiter.check("login:1")).doesNotThrowAnyException();
		limiter.recordFailure("login:1");
		assertThatThrownBy(() -> limiter.check("login:1")).isInstanceOf(ApiException.class);
		limiter.reset("login:1");
		assertThatCode(() -> limiter.check("login:1")).doesNotThrowAnyException();
	}

	@Test
	void blocksAddressAfterConfiguredFailures() {
		AuthRateLimiter limiter = new AuthRateLimiter(
				new AuthProperties(false, 12, 8, 2, Duration.ofMinutes(15)),
				Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC));
		limiter.recordFailure("ip:1");
		assertThatCode(() -> limiter.check("ip:1", 2)).doesNotThrowAnyException();
		limiter.recordFailure("ip:1");
		assertThatThrownBy(() -> limiter.check("ip:1", 2)).isInstanceOf(ApiException.class);
	}
}
