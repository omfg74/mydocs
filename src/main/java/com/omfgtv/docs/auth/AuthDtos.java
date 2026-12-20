package com.omfgtv.docs.auth;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

	private AuthDtos() {
	}

	public record RegisterRequest(
			@NotBlank @Email String email,
			@NotBlank @Size(min = 12, max = 128) String password
	) {
	}

	public record LoginRequest(
			@NotBlank @Email String email,
			@NotBlank @Size(max = 128) String password
	) {
	}

	public record UserResponse(UUID id, String email) {
	}

	public record CsrfResponse(String headerName, String cookieName) {
	}

	public record RegistrationStatusResponse(boolean open) {
	}
}
