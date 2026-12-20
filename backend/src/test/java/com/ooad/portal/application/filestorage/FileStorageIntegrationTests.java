package com.ooad.portal.application.filestorage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end integration tests for {@code /api/v1/files/*} Presigned URL
 * upload/confirm/download-url, purpose-based validation, and delete
 * authorization (SON-06).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileStorageIntegrationTests {

	private static final byte[] PDF_BYTES = "%PDF-1.7 enterprise proof".getBytes(StandardCharsets.US_ASCII);
	private static final byte[] ZIP_BYTES = new byte[]{'P', 'K', 0x03, 0x04, 0x14, 0x00, 0x01, 0x02};
	private static final String SAMPLE_SHA256 = "b".repeat(64);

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
	void anonymousCanPresignAndConfirmEnterpriseProofButNotSubmission() throws Exception {
		String proofPresign = objectMapper.writeValueAsString(Map.of("originalFilename", "license.pdf", "contentType",
				"application/pdf", "sizeBytes", PDF_BYTES.length, "purpose", "ENTERPRISE_PROOF"));
		MvcResult presignResult = mockMvc
				.perform(post("/api/v1/files/presign-upload").contentType(MediaType.APPLICATION_JSON)
						.content(proofPresign))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.uploadUrl").isNotEmpty()).andReturn();

		String objectKey = objectMapper.readTree(presignResult.getResponse().getContentAsString()).at("/data/objectKey")
				.asText();
		inMemoryStorage.putObject(objectKey, PDF_BYTES, "application/pdf");

		String confirmBody = objectMapper
				.writeValueAsString(Map.of("objectKey", objectKey, "originalFilename", "license.pdf", "contentType",
						"application/pdf", "sha256Hash", SAMPLE_SHA256, "purpose", "ENTERPRISE_PROOF"));
		mockMvc.perform(
				post("/api/v1/files/confirm-upload").contentType(MediaType.APPLICATION_JSON).content(confirmBody))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.id").isNumber())
				.andExpect(jsonPath("$.data.sha256Hash").value(SAMPLE_SHA256))
				.andExpect(jsonPath("$.data.filePurpose").value("ENTERPRISE_PROOF"));

		String submissionPresign = objectMapper.writeValueAsString(Map.of("originalFilename", "code.zip", "contentType",
				"application/zip", "sizeBytes", ZIP_BYTES.length, "purpose", "SUBMISSION"));
		mockMvc.perform(
				post("/api/v1/files/presign-upload").contentType(MediaType.APPLICATION_JSON).content(submissionPresign))
				.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void authenticatedStudentCanPresignConfirmDownloadUrlAndDeleteOwnSubmission() throws Exception {
		String studentToken = loginAndGetToken("student@portal.local", "Portal@123");

		String presignBody = objectMapper.writeValueAsString(Map.of("originalFilename", "milestone1.zip", "contentType",
				"application/zip", "sizeBytes", ZIP_BYTES.length, "purpose", "SUBMISSION"));
		MvcResult presignResult = mockMvc
				.perform(post("/api/v1/files/presign-upload").contentType(MediaType.APPLICATION_JSON)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken).content(presignBody))
				.andExpect(status().isOk()).andReturn();

		String objectKey = objectMapper.readTree(presignResult.getResponse().getContentAsString()).at("/data/objectKey")
				.asText();
		inMemoryStorage.putObject(objectKey, ZIP_BYTES, "application/zip");

		String confirmBody = objectMapper
				.writeValueAsString(Map.of("objectKey", objectKey, "originalFilename", "milestone1.zip", "contentType",
						"application/zip", "sha256Hash", SAMPLE_SHA256, "purpose", "SUBMISSION"));
		MvcResult confirmResult = mockMvc
				.perform(post("/api/v1/files/confirm-upload").contentType(MediaType.APPLICATION_JSON)
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken).content(confirmBody))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.originalFilename").value("milestone1.zip"))
				.andReturn();

		JsonNode json = objectMapper.readTree(confirmResult.getResponse().getContentAsString());
		long fileId = json.at("/data/id").asLong();

		mockMvc.perform(get("/api/v1/files/" + fileId + "/download-url").header(HttpHeaders.AUTHORIZATION,
				"Bearer " + studentToken)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.downloadUrl").isNotEmpty())
				.andExpect(jsonPath("$.data.sha256Hash").value(SAMPLE_SHA256));

		mockMvc.perform(delete("/api/v1/files/" + fileId).header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
		assertThat(inMemoryStorage.exists(objectKey)).isFalse();

		mockMvc.perform(get("/api/v1/files/" + fileId + "/download-url").header(HttpHeaders.AUTHORIZATION,
				"Bearer " + studentToken)).andExpect(status().isNotFound());
	}

	@Test
	void rejectsSpoofedPdfDuringConfirmAndDeletesObjectFromStorage() throws Exception {
		String presignBody = objectMapper.writeValueAsString(Map.of("originalFilename", "fake.pdf", "contentType",
				"application/pdf", "sizeBytes", 10, "purpose", "ENTERPRISE_PROOF"));
		MvcResult presignResult = mockMvc.perform(
				post("/api/v1/files/presign-upload").contentType(MediaType.APPLICATION_JSON).content(presignBody))
				.andExpect(status().isOk()).andReturn();

		String objectKey = objectMapper.readTree(presignResult.getResponse().getContentAsString()).at("/data/objectKey")
				.asText();
		inMemoryStorage.putObject(objectKey, "plain text".getBytes(StandardCharsets.UTF_8), "application/pdf");

		String confirmBody = objectMapper
				.writeValueAsString(Map.of("objectKey", objectKey, "originalFilename", "fake.pdf", "contentType",
						"application/pdf", "sha256Hash", SAMPLE_SHA256, "purpose", "ENTERPRISE_PROOF"));
		mockMvc.perform(
				post("/api/v1/files/confirm-upload").contentType(MediaType.APPLICATION_JSON).content(confirmBody))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));

		assertThat(inMemoryStorage.exists(objectKey)).isFalse();
	}

	private String loginAndGetToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult result = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		return objectMapper.readTree(result.getResponse().getContentAsString()).at("/data/accessToken").asText();
	}
}
