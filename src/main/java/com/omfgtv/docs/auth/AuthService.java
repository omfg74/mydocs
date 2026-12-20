package com.omfgtv.docs.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.omfgtv.docs.common.ApiException;
import com.omfgtv.docs.common.ErrorCode;
import com.omfgtv.docs.config.AuthProperties;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;
	private final CsrfTokenRepository csrfTokenRepository;
	private final RegistrationPolicy registrationPolicy;
	private final RegistrationLock registrationLock;
	private final AuthRateLimiter authRateLimiter;
	private final AuthProperties authProperties;

	public AuthService(
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository,
			CsrfTokenRepository csrfTokenRepository,
			RegistrationPolicy registrationPolicy,
			RegistrationLock registrationLock,
			AuthRateLimiter authRateLimiter,
			AuthProperties authProperties
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
		this.csrfTokenRepository = csrfTokenRepository;
		this.registrationPolicy = registrationPolicy;
		this.registrationLock = registrationLock;
		this.authRateLimiter = authRateLimiter;
		this.authProperties = authProperties;
	}

	public boolean registrationOpen() {
		return registrationPolicy.isOpen();
	}

	@Transactional
	public AuthDtos.UserResponse register(
			AuthDtos.RegisterRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse
	) {
		String ipKey = ipKey(httpRequest);
		String rateKey = rateKey(httpRequest, "register");
		authRateLimiter.check(ipKey, authProperties.maxFailedPerIp());
		authRateLimiter.check(rateKey);
		registrationLock.acquire();
		if (!registrationPolicy.isOpen()) {
			recordFailure(ipKey, rateKey);
			throw new ApiException(ErrorCode.FORBIDDEN, HttpStatus.FORBIDDEN, "Registration is closed");
		}
		if (request.password().length() < authProperties.passwordMinLength()) {
			throw new ApiException(
					ErrorCode.VALIDATION_ERROR,
					HttpStatus.BAD_REQUEST,
					"Password must be at least " + authProperties.passwordMinLength() + " characters");
		}
		String email = request.email().trim().toLowerCase();
		if (userRepository.existsByEmail(email)) {
			recordFailure(ipKey, rateKey);
			throw new ApiException(ErrorCode.CONFLICT, HttpStatus.CONFLICT, "Unable to register");
		}
		User user = new User();
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		userRepository.save(user);
		authRateLimiter.reset(rateKey);
		authRateLimiter.reset(ipKey);
		return authenticate(email, request.password(), httpRequest, httpResponse);
	}

	public AuthDtos.UserResponse login(
			AuthDtos.LoginRequest request,
			HttpServletRequest httpRequest,
			HttpServletResponse httpResponse
	) {
		String email = request.email().trim().toLowerCase();
		String ipKey = ipKey(httpRequest);
		String rateKey = rateKey(httpRequest, "login:" + email);
		authRateLimiter.check(ipKey, authProperties.maxFailedPerIp());
		authRateLimiter.check(rateKey);
		try {
			AuthDtos.UserResponse response = authenticate(email, request.password(), httpRequest, httpResponse);
			authRateLimiter.reset(rateKey);
			authRateLimiter.reset(ipKey);
			return response;
		} catch (AuthenticationException ex) {
			recordFailure(ipKey, rateKey);
			throw ex;
		}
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
		httpRequest.getSession(true);
		httpRequest.changeSessionId();
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		securityContextRepository.saveContext(context, httpRequest, httpResponse);
		csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(httpRequest), httpRequest, httpResponse);
		AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();
		return new AuthDtos.UserResponse(principal.getId(), principal.getUsername());
	}

	private void recordFailure(String ipKey, String rateKey) {
		authRateLimiter.recordFailure(ipKey);
		authRateLimiter.recordFailure(rateKey);
	}

	private static String ipKey(HttpServletRequest request) {
		return "ip:" + clientIp(request);
	}

	private static String rateKey(HttpServletRequest request, String action) {
		return action + ":" + clientIp(request);
	}

	private static String clientIp(HttpServletRequest request) {
		return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
	}
}
