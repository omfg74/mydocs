package com.omfgtv.docs.auth;

import org.springframework.stereotype.Component;

import com.omfgtv.docs.config.AuthProperties;

@Component
public class RegistrationPolicy {

	private final AuthProperties authProperties;
	private final UserRepository userRepository;

	public RegistrationPolicy(AuthProperties authProperties, UserRepository userRepository) {
		this.authProperties = authProperties;
		this.userRepository = userRepository;
	}

	public boolean isOpen() {
		return authProperties.registrationEnabled() || userRepository.count() == 0;
	}
}
