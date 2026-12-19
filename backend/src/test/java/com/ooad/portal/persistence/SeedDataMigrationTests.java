package com.ooad.portal.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.AdministratorRepository;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.PermissionRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifies Flyway V3 development seed migration populates 4 roles, 19 RBAC
 * permissions, and 4 complete dev accounts without breaking identity sequences.
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SeedDataMigrationTests {

	@Autowired
	private Flyway flyway;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private PermissionRepository permissionRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AdministratorRepository administratorRepository;

	@Autowired
	private EnterpriseRepository enterpriseRepository;

	@Autowired
	private LecturerRepository lecturerRepository;

	@Autowired
	private StudentRepository studentRepository;

	@Test
	void flywayV3SeedsRolesPermissionsAndFourDevAccounts() {
		assertThat(flyway.info().applied()).extracting(info -> info.getVersion().getVersion()).contains("0", "1", "2",
				"3");

		Role adminRole = roleRepository.findByCode("ADMIN").orElseThrow();
		assertThat(roleRepository.findWithPermissionsById(adminRole.getId()).orElseThrow().getPermissions())
				.isNotEmpty();
		assertThat(roleRepository.count()).isGreaterThanOrEqualTo(4);
		assertThat(permissionRepository.count()).isGreaterThanOrEqualTo(19);

		assertThat(userRepository.findByEmailIgnoreCase("admin@portal.local")).isPresent();
		assertThat(userRepository.findByEmailIgnoreCase("enterprise@portal.local")).isPresent();
		assertThat(userRepository.findByEmailIgnoreCase("lecturer@portal.local")).isPresent();
		assertThat(userRepository.findByEmailIgnoreCase("student@portal.local")).isPresent();

		assertThat(administratorRepository.findByAdminCode("ADM001")).isPresent();
		assertThat(enterpriseRepository.findByTaxCode("0100000001")).isPresent();
		assertThat(lecturerRepository.findByLecturerCode("GV001")).isPresent();
		assertThat(studentRepository.findByStudentCode("SV001")).isPresent();

		// Ensure identity sequence stays synchronized after seed inserts
		Role studentRole = roleRepository.findByCode("STUDENT").orElseThrow();
		User newlyInserted = userRepository.saveAndFlush(
				new User("post-seed@portal.local", "hash", "Post Seed User", null, AccountStatus.ACTIVE, studentRole));
		assertThat(newlyInserted.getId()).isPositive();
	}
}
