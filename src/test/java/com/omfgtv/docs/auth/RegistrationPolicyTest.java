package com.omfgtv.docs.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.omfgtv.docs.config.AuthProperties;

class RegistrationPolicyTest {

	@Test
	void opensOnlyForBootstrapOrExplicitFlag() {
		UserRepository users = mock(UserRepository.class);
		AuthProperties closed = new AuthProperties(false, 12, 8, 24, Duration.ofMinutes(15));
		RegistrationPolicy policy = new RegistrationPolicy(closed, users);

		when(users.count()).thenReturn(0L);
		assertThat(policy.isOpen()).isTrue();

		when(users.count()).thenReturn(1L);
		assertThat(policy.isOpen()).isFalse();

		RegistrationPolicy open = new RegistrationPolicy(
				new AuthProperties(true, 12, 8, 24, Duration.ofMinutes(15)),
				users);
		assertThat(open.isOpen()).isTrue();
	}
}
