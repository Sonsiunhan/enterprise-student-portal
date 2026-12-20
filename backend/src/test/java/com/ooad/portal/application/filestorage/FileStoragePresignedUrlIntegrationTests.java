package com.ooad.portal.application.filestorage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.services.filestorage.internal.storage.InMemoryObjectStorageClient;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end MockMvc integration tests covering the zero-RAM MinIO Presigned
 * URL flow (presign-upload -> direct MinIO PUT -> confirm-upload ->
 * download-url) and post-upload magic-byte cleanup.
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileStoragePresignedUrlIntegrationTests {

	private static final String VALID_SHA256 = "a".repeat(64);

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private InMemoryObjectStorageClient inMemoryStorage;

	@BeforeEach
	void clearStorage() {
		inMemoryStorage.clear();
	}

	@Test
	void anonymousEnterpriseProofPresignConfirmAndAuthenticatedDownloadUrlSucceed() throws Exception {
		// 1. Anonymous enterprise requests presigned PUT URL for ENTERPRISE_PROOF
		String presignBody = objectMapper.writeValueAsString(Map.of("originalFilename", "giay-phep.pdf", "contentType",
				"application/pdf", "sizeBytes", 2048, "purpose", "ENTERPRISE_PROOF"));

		MvcResult presignRes = mockMvc
				.perform(post("/api/v1/files/presign-upload").contentType(MediaType.APPLICATION_JSON)
						.content(presignBody))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.uploadUrl").isNotEmpty())
				.andExpect(jsonPath("$.data.expiresInSeconds").value(600)).andReturn();

		String objectKey = objectMapper.readTree(presignRes.getResponse().getContentAsString()).path("data")
				.path("objectKey").asText();

		// 2. Simulate browser PUT directly to MinIO (bypassing backend)
		byte[] validPdf = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
		inMemoryStorage.putObject(objectKey, validPdf, "application/pdf");

		// 3. Confirm upload -> backend verifies real size + 16-byte magic header and
		// saves metadata
		String confirmBody = objectMapper
				.writeValueAsString(Map.of("objectKey", objectKey, "originalFilename", "giay-phep.pdf", "contentType",
						"application/pdf", "sha256Hash", VALID_SHA256, "purpose", "ENTERPRISE_PROOF"));

		MvcResult confirmRes = mockMvc
				.perform(post("/api/v1/files/confirm-upload").contentType(MediaType.APPLICATION_JSON)
						.content(confirmBody))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.originalFilename").value("giay-phep.pdf"))
				.andExpect(jsonPath("$.data.sizeBytes").value(validPdf.length))
				.andExpect(jsonPath("$.data.sha256Hash").value(VALID_SHA256)).andReturn();

		long fileId = objectMapper.readTree(confirmRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();

		// 4. Anonymous cannot request download-url -> 401
		mockMvc.perform(get("/api/v1/files/" + fileId + "/download-url")).andExpect(status().isUnauthorized());

		// 5. Authenticated Admin obtains presigned GET download URL -> 200
		String adminToken = loginAndGetAccessToken("admin@portal.local", "Portal@123");
		mockMvc.perform(
				get("/api/v1/files/" + fileId + "/download-url").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.downloadUrl").isNotEmpty())
				.andExpect(jsonPath("$.data.sha256Hash").value(VALID_SHA256))
				.andExpect(jsonPath("$.data.expiresInSeconds").value(300));
	}

	@Test
	void confirmUploadDeletesSpoofedMagicBytesObjectAndRejectsUnauthorizedPurposes() throws Exception {
		// Anonymous cannot presign SUBMISSION -> 401
		String submissionPresign = objectMapper.writeValueAsString(Map.of("originalFilename", "report.pdf",
				"contentType", "application/pdf", "sizeBytes", 1024, "purpose", "SUBMISSION"));
		mockMvc.perform(
				post("/api/v1/files/presign-upload").contentType(MediaType.APPLICATION_JSON).content(submissionPresign))
				.andExpect(status().isUnauthorized());

		// Oversized file (> 50 MB) is rejected before issuing presigned URL -> 413
		String oversizedPresign = objectMapper.writeValueAsString(Map.of("originalFilename", "huge.pdf", "contentType",
				"application/pdf", "sizeBytes", 55L * 1024L * 1024L, "purpose", "ENTERPRISE_PROOF"));
		mockMvc.perform(
				post("/api/v1/files/presign-upload").contentType(MediaType.APPLICATION_JSON).content(oversizedPresign))
				.andExpect(status().isPayloadTooLarge());

		// Spoofed executable disguised as .pdf is deleted from MinIO during
		// confirm-upload -> 400
		String validPresign = objectMapper.writeValueAsString(Map.of("originalFilename", "fake.pdf", "contentType",
				"application/pdf", "sizeBytes", 512, "purpose", "ENTERPRISE_PROOF"));
		MvcResult presignRes = mockMvc.perform(
				post("/api/v1/files/presign-upload").contentType(MediaType.APPLICATION_JSON).content(validPresign))
				.andExpect(status().isOk()).andReturn();
		String objectKey = objectMapper.readTree(presignRes.getResponse().getContentAsString()).path("data")
				.path("objectKey").asText();

		inMemoryStorage.putObject(objectKey, "MZ-not-a-real-pdf".getBytes(StandardCharsets.US_ASCII),
				"application/pdf");
		assertThat(inMemoryStorage.exists(objectKey)).isTrue();

		String confirmBody = objectMapper
				.writeValueAsString(Map.of("objectKey", objectKey, "originalFilename", "fake.pdf", "contentType",
						"application/pdf", "sha256Hash", VALID_SHA256, "purpose", "ENTERPRISE_PROOF"));
		mockMvc.perform(
				post("/api/v1/files/confirm-upload").contentType(MediaType.APPLICATION_JSON).content(confirmBody))
				.andExpect(status().isBadRequest());

		assertThat(inMemoryStorage.exists(objectKey)).isFalse();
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
