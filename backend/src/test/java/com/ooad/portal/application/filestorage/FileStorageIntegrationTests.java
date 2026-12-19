package com.ooad.portal.application.filestorage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end integration tests for {@code /api/v1/files/*} upload, SHA-256
 * download, purpose-based validation, and delete authorization (SON-06).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileStorageIntegrationTests {

	private static final byte[] PDF_BYTES = "%PDF-1.7 enterprise proof".getBytes(StandardCharsets.US_ASCII);
	private static final byte[] ZIP_BYTES = new byte[]{'P', 'K', 0x03, 0x04, 0x14, 0x00, 0x01, 0x02};

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void anonymousCanUploadEnterpriseProofButNotSubmission() throws Exception {
		MockMultipartFile proofFile = new MockMultipartFile("file", "license.pdf", "application/pdf", PDF_BYTES);
		mockMvc.perform(multipart("/api/v1/files/upload").file(proofFile).param("purpose", "ENTERPRISE_PROOF"))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.id").isNumber()).andExpect(jsonPath("$.data.sha256Hash").isNotEmpty())
				.andExpect(jsonPath("$.data.filePurpose").value("ENTERPRISE_PROOF"));

		MockMultipartFile submissionFile = new MockMultipartFile("file", "code.zip", "application/zip", ZIP_BYTES);
		mockMvc.perform(multipart("/api/v1/files/upload").file(submissionFile).param("purpose", "SUBMISSION"))
				.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
	}

	@Test
	void authenticatedStudentCanUploadDownloadAndDeleteOwnSubmission() throws Exception {
		String studentToken = loginAndGetToken("student@portal.local", "Portal@123");

		MockMultipartFile submissionFile = new MockMultipartFile("file", "milestone1.zip", "application/zip",
				ZIP_BYTES);
		MvcResult uploadResult = mockMvc
				.perform(multipart("/api/v1/files/upload").file(submissionFile).param("purpose", "SUBMISSION")
						.header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.originalFilename").value("milestone1.zip"))
				.andReturn();

		JsonNode json = objectMapper.readTree(uploadResult.getResponse().getContentAsString());
		long fileId = json.at("/data/id").asLong();
		String expectedHash = json.at("/data/sha256Hash").asText();

		MvcResult downloadResult = mockMvc
				.perform(get("/api/v1/files/" + fileId + "/download").header(HttpHeaders.AUTHORIZATION,
						"Bearer " + studentToken))
				.andExpect(status().isOk()).andExpect(header().string("X-Content-SHA256", expectedHash)).andReturn();
		assertThat(downloadResult.getResponse().getContentAsByteArray()).isEqualTo(ZIP_BYTES);

		mockMvc.perform(delete("/api/v1/files/" + fileId).header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));

		mockMvc.perform(get("/api/v1/files/" + fileId + "/download").header(HttpHeaders.AUTHORIZATION,
				"Bearer " + studentToken)).andExpect(status().isNotFound());
	}

	@Test
	void rejectsSpoofedPdfUploadWithBadRequest() throws Exception {
		MockMultipartFile fakePdf = new MockMultipartFile("file", "fake.pdf", "application/pdf",
				"plain text".getBytes(StandardCharsets.UTF_8));
		mockMvc.perform(multipart("/api/v1/files/upload").file(fakePdf).param("purpose", "ENTERPRISE_PROOF"))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
	}

	private String loginAndGetToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult result = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		return objectMapper.readTree(result.getResponse().getContentAsString()).at("/data/accessToken").asText();
	}
}
