package com.omfgtv.docs.auth;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.omfgtv.docs.common.ApiException;
import com.omfgtv.docs.common.ErrorCode;
import org.springframework.http.HttpStatus;

public final class CurrentUser {

	private CurrentUser() {
	}

	public static AppUserPrincipal require() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof AppUserPrincipal principal)) {
			throw new ApiException(ErrorCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED, "Authentication required");
		}
		return principal;
	}

	public static UUID requireId() {
		return require().getId();
	}
}
