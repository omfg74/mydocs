package com.omfgtv.docs.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.omfgtv.docs.common.ApiException;
import com.omfgtv.docs.common.ErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
	}

	@Transactional
	public AuthDtos.UserResponse register(
			AuthDtos.RegisterRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse
	) {
		String email = request.email().trim().toLowerCase();
		if (userRepository.existsByEmail(email)) {
			throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT, "Email is already registered");
		}
		User user = new User();
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		userRepository.save(user);
		return authenticate(email, request.password(), httpRequest, httpResponse);
	}

	public AuthDtos.UserResponse login(
			AuthDtos.LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse
	) {
		return authenticate(request.email().trim().toLowerCase(), request.password(), httpRequest, httpResponse);
	}

	public AuthDtos.UserResponse currentUser() {
		AppUserPrincipal principal = CurrentUser.require();
		return new AuthDtos.UserResponse(principal.getId(), principal.getUsername());
	}

	private AuthDtos.UserResponse authenticate(
			String email,
			String password,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse
	) {
		Authentication authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(email, password));
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		httpRequest.getSession(true);
		securityContextRepository.saveContext(context, httpRequest, httpResponse);
		AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
		return new AuthDtos.UserResponse(principal.getId(), principal.getUsername());
	}
}
