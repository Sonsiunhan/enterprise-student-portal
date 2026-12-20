package com.ooad.portal.application.auditandmonitoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.application.auditandmonitoring.dto.response.ScheduledExportSummary;
import com.ooad.portal.domain.systemmonitoring.AuditLog;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.IncidentRecordRepository;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end integration tests for asynchronous audit logging, audit log
 * filtering, incident tracking, 8-hour scheduled export, and CSV/XLSX report
 * downloads (SON-14, UC07, UC08).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SystemMonitoringIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private AuditLogRepository auditLogRepository;

	@Autowired
	private IncidentRecordRepository incidentRecordRepository;

	@Autowired
	private FileMetadataRepository fileMetadataRepository;

	@Autowired
	private IAuditAndMonitoring auditAndMonitoring;

	private final List<Long> createdFileIds = new ArrayList<>();

	@AfterEach
	void tearDown() {
		incidentRecordRepository.deleteAll();
		auditLogRepository.deleteAll();
		if (!createdFileIds.isEmpty()) {
			fileMetadataRepository.deleteAllById(createdFileIds);
			createdFileIds.clear();
		}
	}

	@Test
	void asyncAuditCapturesLoginAndAdminCanFilterLogs() throws Exception {
		String adminToken = loginAndGetToken("admin@portal.local", "Portal@123");

		// Trigger a denied login as well
		mockMvc.perform(post("/api/v1/auth/login").header("X-Forwarded-For", "203.0.113.42")
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"email":"admin@portal.local","password":"WrongPassword@1"}
						""")).andExpect(status().isUnauthorized());

		waitForAuditLogCount(2);

		mockMvc.perform(get("/api/v1/admin/audit-logs").header("Authorization", "Bearer " + adminToken)
				.param("action", "AUTH_LOGIN").param("businessResult", "DENIED").param("responseStatus", "401"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.items[0].action").value("AUTH_LOGIN"))
				.andExpect(jsonPath("$.data.items[0].sourceIp").value("203.0.113.42"))
				.andExpect(jsonPath("$.data.items[0].responseStatus").value(401))
				.andExpect(jsonPath("$.data.items[0].businessResult").value("DENIED"));

		// Invalid time range returns 400
		Instant now = Instant.now();
		mockMvc.perform(get("/api/v1/admin/audit-logs").header("Authorization", "Bearer " + adminToken)
				.param("from", now.toString()).param("to", now.minusSeconds(300).toString()))
				.andExpect(status().isBadRequest());
	}

	@Test
	void adminManagesIncidentLifecycleLinkedToAuditLog() throws Exception {
		String adminToken = loginAndGetToken("admin@portal.local", "Portal@123");
		AuditLog auditEntry = auditLogRepository.save(new AuditLog(Instant.now(), null, "AUTH_LOGIN", "AUTH", null,
				"198.51.100.8", 401, "DENIED", "Repeated brute force attempt"));

		MvcResult createRes = mockMvc
				.perform(post("/api/v1/admin/incidents").header("Authorization", "Bearer " + adminToken)
						.contentType(MediaType.APPLICATION_JSON).content("""
								{
								  "title": "Suspicious login burst",
								  "description": "Detected 20 failed logins from 198.51.100.8",
								  "severity": "HIGH",
								  "auditLogId": %d
								}
								""".formatted(auditEntry.getId())))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("OPEN"))
				.andExpect(jsonPath("$.data.auditLogId").value(auditEntry.getId()))
				.andExpect(jsonPath("$.data.resolvedAt").isEmpty()).andReturn();

		long incidentId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();

		mockMvc.perform(get("/api/v1/admin/incidents").header("Authorization", "Bearer " + adminToken)
				.param("status", "OPEN").param("severity", "HIGH")).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.items[0].id").value(incidentId));

		mockMvc.perform(patch("/api/v1/admin/incidents/{id}/status", incidentId)
				.header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content("""
						{
						  "status": "RESOLVED",
						  "resolutionNote": "Blocked offending IP range"
						}
						""")).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("RESOLVED"))
				.andExpect(jsonPath("$.data.resolutionNote").value("Blocked offending IP range"))
				.andExpect(jsonPath("$.data.resolvedAt").isNotEmpty());
	}

	@Test
	void adminExportsCsvAndXlsxAndScheduledJobArchivesToStorage() throws Exception {
		String adminToken = loginAndGetToken("admin@portal.local", "Portal@123");
		auditLogRepository.save(new AuditLog(Instant.now(), null, "ENTERPRISE_VERIFY", "ENTERPRISE", "42", "10.10.0.1",
				200, "SUCCESS", "PATCH /api/v1/admin/enterprises/42/verify"));

		// CSV export
		MvcResult csvRes = mockMvc
				.perform(get("/api/v1/admin/audit-logs/export").header("Authorization", "Bearer " + adminToken)
						.param("format", "CSV").param("action", "ENTERPRISE_VERIFY"))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("text/csv")))
				.andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".csv")))
				.andExpect(header().string("X-Export-Record-Count", "1")).andReturn();

		String csvText = new String(csvRes.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
		assertThat(csvText).startsWith("\uFEFFID,Timestamp (UTC),");
		assertThat(csvText).contains("ENTERPRISE_VERIFY");

		// XLSX export
		MvcResult xlsxRes = mockMvc
				.perform(get("/api/v1/admin/audit-logs/export").header("Authorization", "Bearer " + adminToken)
						.param("format", "XLSX").param("action", "ENTERPRISE_VERIFY"))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Type",
						"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
				.andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
				.andExpect(header().string("X-Export-Record-Count", "1")).andReturn();

		try (XSSFWorkbook workbook = new XSSFWorkbook(
				new ByteArrayInputStream(xlsxRes.getResponse().getContentAsByteArray()))) {
			Sheet sheet = workbook.getSheet("Audit Logs");
			assertThat(sheet).isNotNull();
			assertThat(sheet.getRow(1).getCell(4).getStringCellValue()).isEqualTo("ENTERPRISE_VERIFY");
			assertThat(sheet.getRow(1).getCell(6).getStringCellValue()).isEqualTo("42");
		}

		// 8-hour scheduled automatic log export job
		ScheduledExportSummary summary = auditAndMonitoring.runScheduledLogExport();
		assertThat(summary.storedFileId()).isNotNull();
		createdFileIds.add(summary.storedFileId());
		assertThat(summary.recordCount()).isGreaterThanOrEqualTo(1);
		assertThat(fileMetadataRepository.findById(summary.storedFileId())).isPresent();
	}

	@Test
	void nonAdminCannotAccessMonitoringOrExportEndpoints() throws Exception {
		String studentToken = loginAndGetToken("student@portal.local", "Portal@123");

		mockMvc.perform(get("/api/v1/admin/audit-logs").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/admin/audit-logs/export").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/admin/incidents").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());
	}

	private String loginAndGetToken(String email, String password) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email":"%s","password":"%s"}
				""".formatted(email, password))).andExpect(status().isOk()).andReturn();
		JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
		return root.path("data").path("accessToken").asText();
	}

	private void waitForAuditLogCount(long expectedMinimum) throws InterruptedException {
		long deadline = System.currentTimeMillis() + 3000L;
		while (System.currentTimeMillis() < deadline) {
			if (auditLogRepository.count() >= expectedMinimum) {
				return;
			}
			Thread.sleep(50L);
		}
		assertThat(auditLogRepository.count()).isGreaterThanOrEqualTo(expectedMinimum);
	}
}
