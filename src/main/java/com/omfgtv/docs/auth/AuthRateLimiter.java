package com.omfgtv.docs.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.omfgtv.docs.common.ApiException;
import com.omfgtv.docs.common.ErrorCode;
import com.omfgtv.docs.config.AuthProperties;

@Component
public class AuthRateLimiter {

	private final AuthProperties authProperties;
	private final Clock clock;
	private final ConcurrentHashMap<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

	@Autowired
	public AuthRateLimiter(AuthProperties authProperties) {
		this(authProperties, Clock.systemUTC());
	}

	AuthRateLimiter(AuthProperties authProperties, Clock clock) {
		this.authProperties = authProperties;
		this.clock = clock;
	}

	public void check(String key) {
		check(key, authProperties.maxFailedLogins());
	}

	public void check(String key, int maxFailures) {
		Deque<Instant> attempts = failures.get(key);
		if (attempts == null) {
			return;
		}
		synchronized (attempts) {
			prune(attempts);
			if (attempts.size() >= maxFailures) {
				throw new ApiException(
						ErrorCode.TOO_MANY_REQUESTS,
						HttpStatus.TOO_MANY_REQUESTS,
						"Too many attempts. Try again later");
			}
		}
	}

	public void recordFailure(String key) {
		Deque<Instant> attempts = failures.computeIfAbsent(key, ignored -> new ArrayDeque<>());
		synchronized (attempts) {
			prune(attempts);
			attempts.addLast(clock.instant());
		}
	}

	public void reset(String key) {
		failures.remove(key);
	}

	private void prune(Deque<Instant> attempts) {
		Instant cutoff = clock.instant().minus(window());
		while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
			attempts.removeFirst();
		}
	}

	private Duration window() {
		Duration window = authProperties.loginWindow();
		return window == null || window.isZero() || window.isNegative() ? Duration.ofMinutes(15) : window;
	}
}
