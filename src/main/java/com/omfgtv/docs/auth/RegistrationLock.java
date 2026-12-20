package com.omfgtv.docs.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class RegistrationLock {

	private static final long LOCK_ID = 1_301_501L;

	private final JdbcTemplate jdbcTemplate;

	public RegistrationLock(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public void acquire() {
		jdbcTemplate.execute("SELECT pg_advisory_xact_lock(" + LOCK_ID + ")");
	}
}
