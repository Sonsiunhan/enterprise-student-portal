package com.ooad.portal.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import java.sql.Connection;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Verifies that Flyway migrations V0..V4 and core REST API flows execute
 * cleanly against a real PostgreSQL instance when {@code TEST_DB_URL} points to
 * PostgreSQL (SON-17).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = "jdbc:postgresql:.*")
class PostgresIntegrationVerificationTests {

	@Autowired
	private DataSource dataSource;

	@Autowired
	private Flyway flyway;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private AuditLogRepository auditLogRepository;

	@AfterEach
	void tearDown() {
		auditLogRepository.deleteAll();
	}

	@Test
	void runsAgainstRealPostgresAndAppliesAllFlywayMigrations() throws Exception {
		try (Connection connection = dataSource.getConnection()) {
			String productName = connection.getMetaData().getDatabaseProductName();
			assertThat(productName).containsIgnoringCase("PostgreSQL");
		}

		MigrationInfo[] applied = flyway.info().applied();
		assertThat(applied).extracting(info -> info.getVersion().getVersion()).contains("0", "1", "2", "3", "4");
	}

	@Test
	void coreAuthMonitoringAndAcademicSyncEndpointsWorkOnRealPostgres() throws Exception {
		MvcResult loginRes = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
						{"email":"admin@portal.local","password":"Portal@123"}
						""")).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true)).andReturn();

		JsonNode root = objectMapper.readTree(loginRes.getResponse().getContentAsString());
		String adminToken = root.path("data").path("accessToken").asText();
		assertThat(adminToken).isNotBlank();

		mockMvc.perform(get("/api/v1/admin/audit-logs").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));

		mockMvc.perform(get("/api/v1/admin/academic-sync/semesters").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(3));
	}
}
