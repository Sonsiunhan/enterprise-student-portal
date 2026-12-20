package com.ooad.portal.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Administrator;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.config.JpaAuditingConfig;
import com.ooad.portal.persistence.repository.accountmanagement.AdministratorRepository;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.PermissionRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Slice tests verifying JPA mapping, auditing, relationships, and constraints
 * for {@code Domain.AccountManagement}.
 *
 * @author @Sonsiunhan
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class AccountManagementRepositoryTests {

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private PermissionRepository permissionRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private StudentRepository studentRepository;

	@Autowired
	private LecturerRepository lecturerRepository;

	@Autowired
	private EnterpriseRepository enterpriseRepository;

	@Autowired
	private AdministratorRepository administratorRepository;

	@Test
	void savesRoleWithPermissionsAndAuditingTimestamps() {
		Permission customPerm = permissionRepository
				.saveAndFlush(new Permission("CUSTOM_TEST_PERM", "Custom perm", "ACCOUNT", "Test permission"));
		Role customRole = new Role("CUSTOM_TEST_ROLE", "Custom Role", "Test role");
		customRole.replacePermissions(Set.of(customPerm));

		Role saved = roleRepository.saveAndFlush(customRole);

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getCreatedAt()).isNotNull();
		assertThat(saved.getUpdatedAt()).isNotNull();

		Role loaded = roleRepository.findWithPermissionsById(saved.getId()).orElseThrow();
		assertThat(loaded.getPermissions()).extracting(Permission::getCode).containsExactly("CUSTOM_TEST_PERM");
	}

	@Test
	void savesAllFourUserProfilesWithSharedPrimaryKeysAndEnforcesLockout() {
		Role studentRole = findOrCreateRole("STUDENT", "Student");
		Role lecturerRole = findOrCreateRole("LECTURER", "Lecturer");
		Role enterpriseRole = findOrCreateRole("ENTERPRISE", "Enterprise");
		Role adminRole = findOrCreateRole("ADMIN", "Admin");

		User studentUser = userRepository.saveAndFlush(
				new User("sv01@vnu.edu.vn", "hash1", "Nguyen Van A", "0901111111", AccountStatus.ACTIVE, studentRole));
		Student student = studentRepository
				.saveAndFlush(new Student(studentUser, "24020001", "Software Engineering", "K69"));
		assertThat(student.getUserId()).isEqualTo(studentUser.getId());
		assertThat(studentRepository.findByStudentCode("24020001")).isPresent();

		User lecturerUser = userRepository.saveAndFlush(
				new User("gv01@vnu.edu.vn", "hash2", "Tran Thi B", "0902222222", AccountStatus.ACTIVE, lecturerRole));
		Lecturer lecturer = lecturerRepository.saveAndFlush(new Lecturer(lecturerUser, "GV-TEST-01", "CNPM", "TS."));
		assertThat(lecturer.getUserId()).isEqualTo(lecturerUser.getId());
		assertThat(lecturerRepository.findByLecturerCode("GV-TEST-01")).isPresent();

		User enterpriseUser = userRepository.saveAndFlush(new User("hr@acme.vn", "hash3", "Acme Contact", "0903333333",
				AccountStatus.PENDING_VERIFICATION, enterpriseRole));
		Enterprise enterprise = enterpriseRepository.saveAndFlush(new Enterprise(enterpriseUser, "Acme Corp",
				"0101234567", "Le Van C", "https://acme.vn", "Software partner", null));
		assertThat(enterprise.getUserId()).isEqualTo(enterpriseUser.getId());
		assertThat(enterpriseRepository
				.findByVerificationStatus(EnterpriseVerificationStatus.PENDING_VERIFICATION, PageRequest.of(0, 10))
				.getTotalElements()).isGreaterThanOrEqualTo(1);

		User adminUser = userRepository.saveAndFlush(
				new User("admin@vnu.edu.vn", "hash4", "System Admin", "0904444444", AccountStatus.ACTIVE, adminRole));
		Administrator admin = administratorRepository
				.saveAndFlush(new Administrator(adminUser, "ADM-TEST-01", "IT Center"));
		assertThat(admin.getUserId()).isEqualTo(adminUser.getId());
		assertThat(administratorRepository.findByAdminCode("ADM-TEST-01")).isPresent();

		Instant now = Instant.parse("2026-12-19T10:00:00Z");
		for (int i = 0; i < 4; i++) {
			studentUser.recordFailedLogin(now);
			assertThat(studentUser.isLocked(now)).isFalse();
		}
		studentUser.recordFailedLogin(now);
		assertThat(studentUser.isLocked(now)).isTrue();
		assertThat(studentUser.getLockedUntil()).isEqualTo(now.plus(User.LOCKOUT_DURATION));
		assertThat(studentUser.toString()).doesNotContain("hash1");
	}

	@Test
	void rejectsDuplicateEmailConstraint() {
		Role role = findOrCreateRole("STUDENT", "Student");
		userRepository.saveAndFlush(new User("dup@vnu.edu.vn", "hash1", "User 1", null, AccountStatus.ACTIVE, role));

		assertThatThrownBy(() -> userRepository
				.saveAndFlush(new User("dup@vnu.edu.vn", "hash2", "User 2", null, AccountStatus.ACTIVE, role)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private Role findOrCreateRole(String code, String name) {
		return roleRepository.findByCode(code).orElseGet(() -> roleRepository.saveAndFlush(new Role(code, name, name)));
	}
}
