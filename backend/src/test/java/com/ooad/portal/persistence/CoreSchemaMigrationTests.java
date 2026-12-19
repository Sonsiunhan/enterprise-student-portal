package com.ooad.portal.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.util.HashSet;
import java.util.Set;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifies Flyway V1 migration creates all 11 core platform tables cleanly.
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@ActiveProfiles("test")
class CoreSchemaMigrationTests {

	private static final Set<String> EXPECTED_TABLES = Set.of("roles", "permissions", "role_permissions", "users",
			"file_metadata", "students", "lecturers", "enterprises", "administrators", "audit_logs",
			"incident_records");

	@Autowired
	private Flyway flyway;

	@Autowired
	private DataSource dataSource;

	@Test
	void flywayAppliesV1AndCreatesAllCoreTables() throws Exception {
		MigrationInfo[] applied = flyway.info().applied();
		assertThat(applied).extracting(info -> info.getVersion().getVersion()).contains("0", "1");

		Set<String> actualTables = new HashSet<>();
		try (Connection connection = dataSource.getConnection();
				ResultSet rs = connection.getMetaData().getTables(null, null, "%", new String[]{"TABLE"})) {
			while (rs.next()) {
				actualTables.add(rs.getString("TABLE_NAME").toLowerCase());
			}
		}

		assertThat(actualTables).containsAll(EXPECTED_TABLES);
	}
}
