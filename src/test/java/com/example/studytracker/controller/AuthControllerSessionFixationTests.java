package com.example.studytracker.controller;

import com.example.studytracker.services.AuthService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerSessionFixationTests {
	@AfterEach
	void clearSecurityContext() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void successfulLoginChangesSessionIdAndSavesSecurityContext() {
		AuthService authService = mock(AuthService.class);
		var repository = new HttpSessionSecurityContextRepository();
		var controller = new AuthController(authService, repository);
		var request = new MockHttpServletRequest();
		var initialSession = new MockHttpSession();
		request.setSession(initialSession);
		String oldSessionId = initialSession.getId();
		var response = new MockHttpServletResponse();
		var authentication = new UsernamePasswordAuthenticationToken("learner@example.com", "", List.of());
		when(authService.authenticate("learner@example.com", "password")).thenReturn(authentication);

		var result = controller.login(Map.of("email", "learner@example.com", "password", "password"), request, response);

		assertEquals(HttpStatus.OK, result.getStatusCode());
		assertNotEquals(oldSessionId, request.getSession(false).getId());
		assertNotNull(request.getSession(false).getAttribute(
				HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
		verify(authService).authenticate("learner@example.com", "password");
	}

	@Test
	void failedLoginDoesNotChangeSessionId() {
		AuthService authService = mock(AuthService.class);
		var controller = new AuthController(authService, new HttpSessionSecurityContextRepository());
		var request = new MockHttpServletRequest();
		var initialSession = new MockHttpSession();
		request.setSession(initialSession);
		String oldSessionId = initialSession.getId();
		when(authService.authenticate("learner@example.com", "wrong"))
				.thenThrow(new BadCredentialsException("Bad credentials"));

		var result = controller.login(Map.of("email", "learner@example.com", "password", "wrong"),
				request, new MockHttpServletResponse());

		assertEquals(HttpStatus.UNAUTHORIZED, result.getStatusCode());
		assertEquals(oldSessionId, request.getSession(false).getId());
	}
}
