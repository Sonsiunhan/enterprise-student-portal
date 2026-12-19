package com.ooad.portal.application.accountmanagement;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end integration tests for {@code UC01} authentication, JWT session
 * access, 5-failure temporary lockout, and logout token revocation.
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void loginMeAndLogoutLifecycleWorksWithSeededAdminAccount() throws Exception {
		String loginBody = objectMapper
				.writeValueAsString(Map.of("email", "admin@portal.local", "password", "Portal@123"));

		MvcResult loginResult = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.data.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.data.user.email").value("admin@portal.local"))
				.andExpect(jsonPath("$.data.user.role").value("ADMIN"))
				.andExpect(jsonPath("$.data.user.permissions", hasSize(greaterThan(0)))).andReturn();

		JsonNode json = objectMapper.readTree(loginResult.getResponse().getContentAsString());
		String accessToken = json.at("/data/accessToken").asText();

		mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.email").value("admin@portal.local"))
				.andExpect(jsonPath("$.data.passwordHash").doesNotExist());

		mockMvc.perform(post("/api/v1/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));

		mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
				.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void unauthenticatedAccessToProtectedEndpointReturnsUnified401() throws Exception {
		mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false)).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void invalidLoginPayloadReturnsValidationErrors() throws Exception {
		String invalidBody = objectMapper.writeValueAsString(Map.of("email", "not-an-email", "password", ""));

		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(invalidBody))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors", hasSize(2)));
	}

	@Test
	void fiveConsecutiveFailedLoginsLockAccountFor15Minutes() throws Exception {
		Role studentRole = roleRepository.findByCode("STUDENT").orElseThrow();
		userRepository.saveAndFlush(new User("lockout-test@portal.local", passwordEncoder.encode("Correct@123"),
				"Lockout Student", null, AccountStatus.ACTIVE, studentRole));

		String wrongBody = objectMapper
				.writeValueAsString(Map.of("email", "lockout-test@portal.local", "password", "Wrong@123"));

		for (int i = 0; i < 4; i++) {
			mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrongBody))
					.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
		}

		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrongBody))
				.andExpect(status().isLocked()).andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));

		String correctBody = objectMapper
				.writeValueAsString(Map.of("email", "lockout-test@portal.local", "password", "Correct@123"));
		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(correctBody))
				.andExpect(status().isLocked()).andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
	}
}
