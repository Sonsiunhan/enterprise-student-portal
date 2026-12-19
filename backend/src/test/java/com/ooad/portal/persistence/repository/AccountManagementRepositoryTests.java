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
		Permission manageUsers = permissionRepository
				.saveAndFlush(new Permission("USER_MANAGE", "Manage users", "ACCOUNT", "Lock/unlock accounts"));
		Role adminRole = new Role("ADMIN", "Administrator", "System admin");
		adminRole.replacePermissions(Set.of(manageUsers));

		Role saved = roleRepository.saveAndFlush(adminRole);

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getCreatedAt()).isNotNull();
		assertThat(saved.getUpdatedAt()).isNotNull();

		Role loaded = roleRepository.findWithPermissionsById(saved.getId()).orElseThrow();
		assertThat(loaded.getPermissions()).extracting(Permission::getCode).containsExactly("USER_MANAGE");
	}

	@Test
	void savesAllFourUserProfilesWithSharedPrimaryKeysAndEnforcesLockout() {
		Role studentRole = roleRepository.saveAndFlush(new Role("STUDENT", "Student", "Student role"));
		Role lecturerRole = roleRepository.saveAndFlush(new Role("LECTURER", "Lecturer", "Lecturer role"));
		Role enterpriseRole = roleRepository.saveAndFlush(new Role("ENTERPRISE", "Enterprise", "Enterprise role"));
		Role adminRole = roleRepository.saveAndFlush(new Role("ADMIN", "Admin", "Admin role"));

		User studentUser = userRepository.saveAndFlush(
				new User("sv01@vnu.edu.vn", "hash1", "Nguyen Van A", "0901111111", AccountStatus.ACTIVE, studentRole));
		Student student = studentRepository
				.saveAndFlush(new Student(studentUser, "24020001", "Software Engineering", "K69"));
		assertThat(student.getUserId()).isEqualTo(studentUser.getId());
		assertThat(studentRepository.findByStudentCode("24020001")).isPresent();

		User lecturerUser = userRepository.saveAndFlush(
				new User("gv01@vnu.edu.vn", "hash2", "Tran Thi B", "0902222222", AccountStatus.ACTIVE, lecturerRole));
		Lecturer lecturer = lecturerRepository.saveAndFlush(new Lecturer(lecturerUser, "GV001", "CNPM", "TS."));
		assertThat(lecturer.getUserId()).isEqualTo(lecturerUser.getId());
		assertThat(lecturerRepository.findByLecturerCode("GV001")).isPresent();

		User enterpriseUser = userRepository.saveAndFlush(new User("hr@acme.vn", "hash3", "Acme Contact", "0903333333",
				AccountStatus.PENDING_VERIFICATION, enterpriseRole));
		Enterprise enterprise = enterpriseRepository.saveAndFlush(new Enterprise(enterpriseUser, "Acme Corp",
				"0101234567", "Le Van C", "https://acme.vn", "Software partner", null));
		assertThat(enterprise.getUserId()).isEqualTo(enterpriseUser.getId());
		assertThat(enterpriseRepository
				.findByVerificationStatus(EnterpriseVerificationStatus.PENDING_VERIFICATION, PageRequest.of(0, 10))
				.getTotalElements()).isEqualTo(1);

		User adminUser = userRepository.saveAndFlush(
				new User("admin@vnu.edu.vn", "hash4", "System Admin", "0904444444", AccountStatus.ACTIVE, adminRole));
		Administrator admin = administratorRepository.saveAndFlush(new Administrator(adminUser, "ADM001", "IT Center"));
		assertThat(admin.getUserId()).isEqualTo(adminUser.getId());
		assertThat(administratorRepository.findByAdminCode("ADM001")).isPresent();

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
		Role role = roleRepository.saveAndFlush(new Role("STUDENT", "Student", "Student role"));
		userRepository.saveAndFlush(new User("dup@vnu.edu.vn", "hash1", "User 1", null, AccountStatus.ACTIVE, role));

		assertThatThrownBy(() -> userRepository
				.saveAndFlush(new User("dup@vnu.edu.vn", "hash2", "User 2", null, AccountStatus.ACTIVE, role)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
