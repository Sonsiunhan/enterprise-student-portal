package com.ooad.portal.application.accountmanagement;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
 * End-to-end MockMvc integration tests verifying UC03 self-service profile
 * retrieval, validation-guarded updates, role-scoped field immutability, and
 * BCrypt password changes ({@code HIEU-01}).
 *
 * @author Hieu
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void rejectsUnauthenticatedAccessToProfileEndpoints() throws Exception {
		mockMvc.perform(get("/api/v1/profile/me")).andExpect(status().isUnauthorized());
		mockMvc.perform(
				put("/api/v1/profile/me").contentType(MediaType.APPLICATION_JSON).content("{\"fullName\":\"Test\"}"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(put("/api/v1/profile/password").contentType(MediaType.APPLICATION_JSON)
				.content("{\"currentPassword\":\"a\",\"newPassword\":\"b1234567\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void studentCanViewAndUpdateContactProfileWhileValidationErrorsPreservePreviousData() throws Exception {
		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");

		mockMvc.perform(get("/api/v1/profile/me").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.email").value("student@portal.local"))
				.andExpect(jsonPath("$.data.role").value("STUDENT"))
				.andExpect(jsonPath("$.data.studentCode").value("SV001"))
				.andExpect(jsonPath("$.data.major").value("Công nghệ phần mềm"))
				.andExpect(jsonPath("$.data.cohort").value("K69"))
				.andExpect(jsonPath("$.data.passwordHash").doesNotExist());

		try {
			String validUpdate = objectMapper
					.writeValueAsString(Map.of("fullName", "Nguyễn Sinh Viên Cập Nhật", "phone", "0911223344"));
			mockMvc.perform(put("/api/v1/profile/me").header("Authorization", "Bearer " + studentToken)
					.contentType(MediaType.APPLICATION_JSON).content(validUpdate)).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.fullName").value("Nguyễn Sinh Viên Cập Nhật"))
					.andExpect(jsonPath("$.data.phone").value("0911223344"))
					.andExpect(jsonPath("$.data.studentCode").value("SV001"));

			// Invalid payload fails with 400 VALIDATION_ERROR and keeps previous saved data
			// intact
			String invalidUpdate = objectMapper
					.writeValueAsString(Map.of("fullName", "   ", "phone", "invalid-phone-###"));
			mockMvc.perform(put("/api/v1/profile/me").header("Authorization", "Bearer " + studentToken)
					.contentType(MediaType.APPLICATION_JSON).content(invalidUpdate)).andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.code").value("VALIDATION_ERROR")).andExpect(jsonPath("$.errors").isArray());

			mockMvc.perform(get("/api/v1/profile/me").header("Authorization", "Bearer " + studentToken))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.data.fullName").value("Nguyễn Sinh Viên Cập Nhật"))
					.andExpect(jsonPath("$.data.phone").value("0911223344"));
		} finally {
			String restoreBody = objectMapper
					.writeValueAsString(Map.of("fullName", "Nguyễn Sinh Viên", "phone", "0900000004"));
			mockMvc.perform(put("/api/v1/profile/me").header("Authorization", "Bearer " + studentToken)
					.contentType(MediaType.APPLICATION_JSON).content(restoreBody)).andExpect(status().isOk());
		}
	}

	@Test
	void enterpriseCanUpdateCompanyDescriptionAndContactProfile() throws Exception {
		String enterpriseToken = loginAndGetAccessToken("enterprise@portal.local", "Portal@123");

		try {
			String updateBody = objectMapper.writeValueAsString(Map.of("fullName", "Đại diện Doanh nghiệp Mới", "phone",
					"0988776655", "companyName", "Công ty Cổ phần Giải pháp Số", "representativeName", "Phạm Giám Đốc",
					"website", "https://digital.portal.local", "description", "Chuyên phát triển nền tảng AI & Cloud"));

			mockMvc.perform(put("/api/v1/profile/me").header("Authorization", "Bearer " + enterpriseToken)
					.contentType(MediaType.APPLICATION_JSON).content(updateBody)).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.fullName").value("Đại diện Doanh nghiệp Mới"))
					.andExpect(jsonPath("$.data.companyName").value("Công ty Cổ phần Giải pháp Số"))
					.andExpect(jsonPath("$.data.representativeName").value("Phạm Giám Đốc"))
					.andExpect(jsonPath("$.data.website").value("https://digital.portal.local"))
					.andExpect(jsonPath("$.data.description").value("Chuyên phát triển nền tảng AI & Cloud"))
					.andExpect(jsonPath("$.data.taxCode").value("0100000001"))
					.andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"));
		} finally {
			String restoreBody = objectMapper.writeValueAsString(Map.of("fullName", "Đại diện Doanh nghiệp Mẫu",
					"phone", "0900000002", "companyName", "Công ty Cổ phần Giải pháp Phần mềm Mẫu",
					"representativeName", "Trần Đại Diện", "website", "https://enterprise.portal.local", "description",
					"Doanh nghiệp đối tác mẫu phục vụ kiểm thử phát triển"));
			mockMvc.perform(put("/api/v1/profile/me").header("Authorization", "Bearer " + enterpriseToken)
					.contentType(MediaType.APPLICATION_JSON).content(restoreBody)).andExpect(status().isOk());
		}
	}

	@Test
	void changePasswordEnforcesCurrentPasswordCheckAndAllowsLoginWithNewPassword() throws Exception {
		String lecturerToken = loginAndGetAccessToken("lecturer@portal.local", "Portal@123");

		// Wrong current password -> 400 BAD_REQUEST (does not revoke session or alter
		// password)
		String wrongOldBody = objectMapper.writeValueAsString(Map.of("currentPassword", "WrongOld@123", "newPassword",
				"NewSecure@2026", "confirmPassword", "NewSecure@2026"));
		mockMvc.perform(put("/api/v1/profile/password").header("Authorization", "Bearer " + lecturerToken)
				.contentType(MediaType.APPLICATION_JSON).content(wrongOldBody)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("BAD_REQUEST"));

		// Too short new password -> 400 VALIDATION_ERROR
		String shortNewBody = objectMapper
				.writeValueAsString(Map.of("currentPassword", "Portal@123", "newPassword", "short"));
		mockMvc.perform(put("/api/v1/profile/password").header("Authorization", "Bearer " + lecturerToken)
				.contentType(MediaType.APPLICATION_JSON).content(shortNewBody)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

		boolean passwordChanged = false;
		try {
			String validChangeBody = objectMapper.writeValueAsString(Map.of("currentPassword", "Portal@123",
					"newPassword", "NewSecure@2026", "confirmPassword", "NewSecure@2026"));
			mockMvc.perform(put("/api/v1/profile/password").header("Authorization", "Bearer " + lecturerToken)
					.contentType(MediaType.APPLICATION_JSON).content(validChangeBody)).andExpect(status().isOk())
					.andExpect(jsonPath("$.success").value(true));
			passwordChanged = true;

			// Old password no longer authenticates
			String oldLoginBody = objectMapper
					.writeValueAsString(Map.of("email", "lecturer@portal.local", "password", "Portal@123"));
			mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(oldLoginBody))
					.andExpect(status().isUnauthorized());

			// New password authenticates cleanly
			String newToken = loginAndGetAccessToken("lecturer@portal.local", "NewSecure@2026");
			org.assertj.core.api.Assertions.assertThat(newToken).isNotBlank();
		} finally {
			if (passwordChanged) {
				String restorePasswordBody = objectMapper.writeValueAsString(Map.of("currentPassword", "NewSecure@2026",
						"newPassword", "Portal@123", "confirmPassword", "Portal@123"));
				mockMvc.perform(put("/api/v1/profile/password").header("Authorization", "Bearer " + lecturerToken)
						.contentType(MediaType.APPLICATION_JSON).content(restorePasswordBody))
						.andExpect(status().isOk());
			}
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
