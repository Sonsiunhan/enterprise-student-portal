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
 * Verifies Flyway V2 migration creates all 16 business workflow tables cleanly.
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@ActiveProfiles("test")
class BusinessSchemaMigrationTests {

	private static final Set<String> EXPECTED_TABLES = Set.of("requirements", "milestones", "requirement_receptions",
			"course_classes", "course_class_students", "assignments", "assignment_milestones", "student_groups",
			"student_group_members", "group_invitations", "milestone_progress", "submissions", "discussion_channels",
			"comments", "academic_evaluations", "enterprise_acceptances");

	@Autowired
	private Flyway flyway;

	@Autowired
	private DataSource dataSource;

	@Test
	void flywayAppliesV2AndCreatesAllBusinessTables() throws Exception {
		MigrationInfo[] applied = flyway.info().applied();
		assertThat(applied).extracting(info -> info.getVersion().getVersion()).contains("0", "1", "2");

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
