package com.omfgtv.docs.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

	private final AuthService authService;
	private final CsrfTokenRepository csrfTokenRepository;
	private final SecurityContextLogoutHandler logoutHandler = new SecurityContextLogoutHandler();

	public AuthController(AuthService authService, CsrfTokenRepository csrfTokenRepository) {
		this.authService = authService;
		this.csrfTokenRepository = csrfTokenRepository;
	}

	@GetMapping("/csrf")
	public AuthDtos.CsrfResponse csrf(HttpServletRequest request, HttpServletResponse response) {
		CsrfToken token = csrfTokenRepository.loadToken(request);
		if (token == null) {
			token = csrfTokenRepository.generateToken(request);
			csrfTokenRepository.saveToken(token, request, response);
		}
		token.getToken();
		return new AuthDtos.CsrfResponse(token.getHeaderName(), "XSRF-TOKEN");
	}

	@GetMapping("/registration")
	public AuthDtos.RegistrationStatusResponse registration() {
		return new AuthDtos.RegistrationStatusResponse(authService.registrationOpen());
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AuthDtos.UserResponse register(
			@Valid @RequestBody AuthDtos.RegisterRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse
	) {
		return authService.register(request, httpRequest, httpResponse);
	}

	@PostMapping("/login")
	public AuthDtos.UserResponse login(
			@Valid @RequestBody AuthDtos.LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse
	) {
		return authService.login(request, httpRequest, httpResponse);
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(HttpServletRequest request, HttpServletResponse response) {
		logoutHandler.logout(request, response, null);
	}

	@GetMapping("/me")
	public AuthDtos.UserResponse me() {
		return authService.currentUser();
	}
}
