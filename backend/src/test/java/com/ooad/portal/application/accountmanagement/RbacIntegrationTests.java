package com.ooad.portal.application.accountmanagement;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import java.util.List;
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
 * End-to-end MockMvc integration tests verifying UC06 RBAC administration,
 * Admin minimum-privilege protection, and immediate permission propagation to
 * active JWT sessions.
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RbacIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private RoleRepository roleRepository;

	@Test
	void enforcesAuthenticationAndRbacManageAuthorityOnAdminRoleEndpoints() throws Exception {
		mockMvc.perform(get("/api/v1/admin/roles")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/v1/admin/permissions")).andExpect(status().isUnauthorized());

		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");
		mockMvc.perform(get("/api/v1/admin/roles").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/admin/permissions").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminListsRolesPermissionsAndCannotStripOwnMinimumPrivileges() throws Exception {
		String adminToken = loginAndGetAccessToken("admin@portal.local", "Portal@123");

		mockMvc.perform(get("/api/v1/admin/roles").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.length()").value(4));

		mockMvc.perform(get("/api/v1/admin/permissions").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(19));

		Role adminRole = roleRepository.findByCode("ADMIN").orElseThrow();
		String emptyBody = objectMapper.writeValueAsString(Map.of("permissionIds", List.of()));

		mockMvc.perform(put("/api/v1/admin/roles/" + adminRole.getId() + "/permissions")
				.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
				.content(emptyBody)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
	}

	@Test
	void updatingStudentRolePermissionsTakesImmediateEffectOnActiveJwtSession() throws Exception {
		String adminToken = loginAndGetAccessToken("admin@portal.local", "Portal@123");
		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");

		Role studentRole = roleRepository
				.findWithPermissionsById(roleRepository.findByCode("STUDENT").orElseThrow().getId()).orElseThrow();
		List<Long> originalPermissionIds = studentRole.getPermissions().stream().map(Permission::getId).toList();
		List<Long> withoutGroupManage = studentRole.getPermissions().stream()
				.filter(p -> !"GROUP_MANAGE".equals(p.getCode())).map(Permission::getId).toList();

		try {
			// Active student session initially has GROUP_MANAGE
			mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + studentToken))
					.andExpect(status().isOk()).andExpect(jsonPath("$.data.permissions", hasItem("GROUP_MANAGE")));

			// Admin removes GROUP_MANAGE from STUDENT role
			String updateBody = objectMapper.writeValueAsString(Map.of("permissionIds", withoutGroupManage));
			mockMvc.perform(put("/api/v1/admin/roles/" + studentRole.getId() + "/permissions")
					.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
					.content(updateBody)).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));

			// Same active student JWT immediately loses GROUP_MANAGE without re-login
			mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + studentToken))
					.andExpect(status().isOk()).andExpect(jsonPath("$.data.permissions", not(hasItem("GROUP_MANAGE"))));
		} finally {
			// Restore original STUDENT permissions so test suite remains isolated
			String restoreBody = objectMapper.writeValueAsString(Map.of("permissionIds", originalPermissionIds));
			mockMvc.perform(put("/api/v1/admin/roles/" + studentRole.getId() + "/permissions")
					.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
					.content(restoreBody)).andExpect(status().isOk());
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
