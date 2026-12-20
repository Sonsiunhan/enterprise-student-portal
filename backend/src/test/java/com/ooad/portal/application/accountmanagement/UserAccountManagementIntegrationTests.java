package com.ooad.portal.application.accountmanagement;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end MockMvc integration tests verifying UC05 administrative user
 * account search, detail editing, self-lock prevention, and immediate JWT
 * session invalidation upon locking ({@code HIEU-02}).
 *
 * @author Hieu
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserAccountManagementIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Test
	void enforcesUserManageAuthorityOnAdminAccountEndpoints() throws Exception {
		mockMvc.perform(get("/api/v1/admin/accounts")).andExpect(status().isUnauthorized());

		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");
		mockMvc.perform(get("/api/v1/admin/accounts").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminSearchesFiltersUpdatesAccountAndCannotLockSelf() throws Exception {
		String adminToken = loginAndGetAccessToken("admin@portal.local", "Portal@123");
		User admin = userRepository.findByEmailIgnoreCase("admin@portal.local").orElseThrow();
		User student = userRepository.findByEmailIgnoreCase("student@portal.local").orElseThrow();

		// Search & filter by keyword + role + status
		mockMvc.perform(get("/api/v1/admin/accounts").header("Authorization", "Bearer " + adminToken)
				.param("keyword", "student@portal.local").param("role", "STUDENT").param("status", "ACTIVE"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.items[0].email").value("student@portal.local"))
				.andExpect(jsonPath("$.data.items[0].passwordHash").doesNotExist());

		// Block admin from locking their own currently logged-in account
		String lockBody = objectMapper.writeValueAsString(Map.of("status", "LOCKED"));
		mockMvc.perform(patch("/api/v1/admin/accounts/" + admin.getId() + "/status")
				.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
				.content(lockBody)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"));

		// Update student's basic information and restore
		try {
			String updateBody = objectMapper.writeValueAsString(
					Map.of("fullName", "Nguyễn Sinh Viên Được Admin Sửa", "phone", "0933445566", "role", "STUDENT"));
			mockMvc.perform(
					put("/api/v1/admin/accounts/" + student.getId()).header("Authorization", "Bearer " + adminToken)
							.contentType(MediaType.APPLICATION_JSON).content(updateBody))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.fullName").value("Nguyễn Sinh Viên Được Admin Sửa"))
					.andExpect(jsonPath("$.data.phone").value("0933445566"));
		} finally {
			String restoreBody = objectMapper.writeValueAsString(
					Map.of("fullName", "Nguyễn Sinh Viên", "phone", "0900000004", "role", "STUDENT"));
			mockMvc.perform(
					put("/api/v1/admin/accounts/" + student.getId()).header("Authorization", "Bearer " + adminToken)
							.contentType(MediaType.APPLICATION_JSON).content(restoreBody))
					.andExpect(status().isOk());
		}
	}

	@Test
	void lockingUserImmediatelyInvalidatesActiveJwtSessionUntilUnlocked() throws Exception {
		String adminToken = loginAndGetAccessToken("admin@portal.local", "Portal@123");
		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");
		User student = userRepository.findByEmailIgnoreCase("student@portal.local").orElseThrow();

		// Student session is active initially
		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isOk());

		try {
			// Admin locks student account
			String lockBody = objectMapper.writeValueAsString(Map.of("status", "LOCKED"));
			mockMvc.perform(patch("/api/v1/admin/accounts/" + student.getId() + "/status")
					.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
					.content(lockBody)).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("LOCKED"));

			// Student's active Bearer JWT is immediately rejected on next request
			mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + studentToken))
					.andExpect(status().isUnauthorized());

			// Locked student cannot log in either
			String loginBody = objectMapper
					.writeValueAsString(Map.of("email", "student@portal.local", "password", "Portal@123"));
			mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody))
					.andExpect(status().isLocked()).andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
		} finally {
			// Unlock student account so remaining tests stay isolated
			String unlockBody = objectMapper.writeValueAsString(Map.of("status", "ACTIVE"));
			mockMvc.perform(patch("/api/v1/admin/accounts/" + student.getId() + "/status")
					.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
					.content(unlockBody)).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.status").value("ACTIVE"));
		}
	}

	private String loginAndGetAccessToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult result = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
		return root.path("data").path("accessToken").asText();
	}
}
