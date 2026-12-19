package com.ooad.portal.application.accountmanagement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.services.notification.InMemoryNotificationEventBroker;
import com.ooad.portal.services.notification.NotificationEventType;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end MockMvc integration tests covering the complete UC02 -> UC04 ->
 * UC01 enterprise lifecycle: anonymous proof upload (MinIO), registration,
 * Kafka admin notification, admin approval, Kafka enterprise notification, and
 * login.
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EnterpriseRegistrationAndVerificationIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private InMemoryNotificationEventBroker notificationBroker;

	@BeforeEach
	void clearBroker() {
		notificationBroker.clear();
	}

	@Test
	void endToEndUploadRegisterVerifyApproveAndLoginFlow() throws Exception {
		// 1. Anonymous enterprise uploads PDF legal proof via SON-06 endpoint
		byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
		MockMultipartFile proofMultipart = new MockMultipartFile("file", "giay-phep-kd.pdf", "application/pdf",
				pdfBytes);

		MvcResult uploadResult = mockMvc
				.perform(multipart("/api/v1/files/upload").file(proofMultipart).param("purpose", "ENTERPRISE_PROOF"))
				.andExpect(status().isCreated()).andReturn();
		long proofFileId = objectMapper.readTree(uploadResult.getResponse().getContentAsString()).path("data")
				.path("id").asLong();

		// 2. Anonymous enterprise registers account via UC02
		String registerBody = objectMapper.writeValueAsString(Map.of("email", "newcorp@acme-e2e.vn", "password",
				"Enterprise@123", "fullName", "Lê Văn Hùng", "phone", "0912345678", "companyName",
				"Công ty Công nghệ ACME E2E", "taxCode", "0399887766", "representativeName", "Lê Giám Đốc", "website",
				"https://acme-e2e.vn", "description", "Đối tác phát triển phần mềm", "proofFileId", proofFileId));

		MvcResult registerResult = mockMvc
				.perform(post("/api/v1/enterprises/register").contentType(MediaType.APPLICATION_JSON)
						.content(registerBody))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.verificationStatus").value("PENDING_VERIFICATION"))
				.andExpect(jsonPath("$.data.accountStatus").value("PENDING_VERIFICATION"))
				.andExpect(jsonPath("$.data.proofFileId").value(proofFileId)).andReturn();

		long enterpriseUserId = objectMapper.readTree(registerResult.getResponse().getContentAsString()).path("data")
				.path("userId").asLong();

		// Verify Kafka notification dispatched to Admin
		assertThat(notificationBroker.getPublishedEvents())
				.anyMatch(e -> e.eventType() == NotificationEventType.ENTERPRISE_REGISTERED
						&& Long.valueOf(enterpriseUserId).equals(e.referenceId()));

		// 3. Duplicate registration is rejected with 409 CONFLICT
		mockMvc.perform(
				post("/api/v1/enterprises/register").contentType(MediaType.APPLICATION_JSON).content(registerBody))
				.andExpect(status().isConflict());

		// 4. Unverified enterprise cannot log in yet -> 403 FORBIDDEN
		String enterpriseLoginBody = objectMapper
				.writeValueAsString(Map.of("email", "newcorp@acme-e2e.vn", "password", "Enterprise@123"));
		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(enterpriseLoginBody))
				.andExpect(status().isForbidden());

		// 5. Student cannot access Admin enterprise verification endpoints -> 403
		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");
		mockMvc.perform(get("/api/v1/admin/enterprises").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());

		// 6. Admin lists pending enterprises, checks detail, and approves -> 200
		String adminToken = loginAndGetAccessToken("admin@portal.local", "Portal@123");
		mockMvc.perform(get("/api/v1/admin/enterprises").param("status", "PENDING_VERIFICATION")
				.param("keyword", "0399887766").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));

		mockMvc.perform(
				get("/api/v1/admin/enterprises/" + enterpriseUserId).header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.proofFileName").value("giay-phep-kd.pdf"));

		// Rejecting without note -> 400 BAD_REQUEST
		String invalidReject = objectMapper.writeValueAsString(Map.of("decision", "REJECTED", "note", ""));
		mockMvc.perform(patch("/api/v1/admin/enterprises/" + enterpriseUserId + "/verify")
				.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
				.content(invalidReject)).andExpect(status().isBadRequest());

		notificationBroker.clear();
		String approveBody = objectMapper
				.writeValueAsString(Map.of("decision", "VERIFIED", "note", "Đã đối chiếu giấy phép kinh doanh"));
		mockMvc.perform(patch("/api/v1/admin/enterprises/" + enterpriseUserId + "/verify")
				.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
				.content(approveBody)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.verificationStatus").value("VERIFIED"))
				.andExpect(jsonPath("$.data.accountStatus").value("ACTIVE"));

		// Verify Kafka notification dispatched to Enterprise
		assertThat(notificationBroker.getPublishedEvents())
				.anyMatch(e -> e.eventType() == NotificationEventType.ENTERPRISE_VERIFICATION_DECIDED
						&& Long.valueOf(enterpriseUserId).equals(e.recipientUserId()));

		// 7. Approved enterprise can now log in and receive a JWT
		mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(enterpriseLoginBody))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.data.user.role").value("ENTERPRISE"));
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
