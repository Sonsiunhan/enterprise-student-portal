package com.ooad.portal.application.accountmanagement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.accountmanagement.dto.request.ChangePasswordRequest;
import com.ooad.portal.application.accountmanagement.dto.request.UpdateProfileRequest;
import com.ooad.portal.application.accountmanagement.dto.response.UserProfileResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.JwtProperties;
import com.ooad.portal.common.security.JwtTokenService;
import com.ooad.portal.common.security.TokenRevocationStore;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Administrator;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.AdministratorRepository;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests verifying {@link ProfileManagementService} and
 * {@link AuthenticationService#changePassword} for UC03 self-service profile
 * management and password change rules.
 *
 * @author Hieu
 */
@ExtendWith(MockitoExtension.class)
class AccountManagementProxyProfileTests {

	@Mock
	private UserRepository userRepository;

	@Mock
	private RoleRepository roleRepository;

	@Mock
	private StudentRepository studentRepository;

	@Mock
	private LecturerRepository lecturerRepository;

	@Mock
	private EnterpriseRepository enterpriseRepository;

	@Mock
	private AdministratorRepository administratorRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	private ProfileManagementService profileService;
	private AuthenticationService authService;

	@BeforeEach
	void setUp() {
		profileService = new ProfileManagementService(userRepository, studentRepository, lecturerRepository,
				enterpriseRepository, administratorRepository);
		JwtTokenService jwtTokenService = new JwtTokenService(
				new JwtProperties("unit-test-secret-key-at-least-32-bytes-long-for-hs256!", 3600_000L, 60L));
		authService = new AuthenticationService(userRepository, roleRepository, passwordEncoder, jwtTokenService,
				new TokenRevocationStore());
	}

	@Test
	void getProfileReturnsStudentAcademicFieldsAndNeverExposesPasswordHash() {
		Role studentRole = new Role("STUDENT", "Sinh viên", null);
		User user = new User("student@portal.local", "secret-bcrypt-hash", "Nguyễn Sinh Viên", "0900000004",
				AccountStatus.ACTIVE, studentRole);
		ReflectionTestUtils.setField(user, "id", 4L);
		Student student = new Student(user, "SV001", "Công nghệ phần mềm", "K69");

		when(userRepository.findById(4L)).thenReturn(Optional.of(user));
		when(studentRepository.findById(4L)).thenReturn(Optional.of(student));

		UserProfileResponse profile = profileService.getProfile(4L);

		assertThat(profile.userId()).isEqualTo(4L);
		assertThat(profile.email()).isEqualTo("student@portal.local");
		assertThat(profile.fullName()).isEqualTo("Nguyễn Sinh Viên");
		assertThat(profile.role()).isEqualTo("STUDENT");
		assertThat(profile.studentCode()).isEqualTo("SV001");
		assertThat(profile.major()).isEqualTo("Công nghệ phần mềm");
		assertThat(profile.cohort()).isEqualTo("K69");
		assertThat(profile.toString()).doesNotContain("secret-bcrypt-hash");
	}

	@Test
	void updateProfileForLecturerUpdatesContactFieldsWithoutAlteringAcademicDepartment() {
		Role lecturerRole = new Role("LECTURER", "Giảng viên", null);
		User user = new User("lecturer@portal.local", "hash", "TS. Nguyễn Giảng Viên", "0900000003",
				AccountStatus.ACTIVE, lecturerRole);
		ReflectionTestUtils.setField(user, "id", 3L);
		Lecturer lecturer = new Lecturer(user, "GV001", "Khoa Công nghệ Thông tin", "TS.");

		when(userRepository.findById(3L)).thenReturn(Optional.of(user));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(lecturerRepository.findById(3L)).thenReturn(Optional.of(lecturer));

		UserProfileResponse updated = profileService.updateProfile(3L, new UpdateProfileRequest(
				"  PGS.TS. Nguyễn Giảng Viên  ", " 0912345678 ", null, null, null, null, "Khoa Giả Mạo"));

		assertThat(updated.fullName()).isEqualTo("PGS.TS. Nguyễn Giảng Viên");
		assertThat(updated.phone()).isEqualTo("0912345678");
		assertThat(updated.department()).isEqualTo("Khoa Công nghệ Thông tin");
		verify(lecturerRepository, never()).save(any());
	}

	@Test
	void updateProfileForEnterpriseUpdatesCompanyDetailsAndRejectsBlankCompanyName() {
		Role enterpriseRole = new Role("ENTERPRISE", "Doanh nghiệp", null);
		User user = new User("enterprise@portal.local", "hash", "Đại diện Cũ", "0900000002", AccountStatus.ACTIVE,
				enterpriseRole);
		ReflectionTestUtils.setField(user, "id", 2L);
		Enterprise enterprise = new Enterprise(user, "Công ty Cũ", "0100000001", "Trần Đại Diện",
				"https://old.portal.local", "Mô tả cũ", null);

		when(userRepository.findById(2L)).thenReturn(Optional.of(user));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(enterpriseRepository.findById(2L)).thenReturn(Optional.of(enterprise));
		when(enterpriseRepository.save(any(Enterprise.class))).thenAnswer(inv -> inv.getArgument(0));

		assertThatThrownBy(() -> profileService.updateProfile(2L,
				new UpdateProfileRequest("Đại diện Mới", "0988888888", "   ", null, null, null, null)))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.VALIDATION_ERROR);

		UserProfileResponse updated = profileService.updateProfile(2L,
				new UpdateProfileRequest("Đại diện Mới", "0988888888", "Công ty Phần mềm Mới", "Lê Giám Đốc",
						"https://new.portal.local", "Mô tả doanh nghiệp mới", null));

		assertThat(updated.fullName()).isEqualTo("Đại diện Mới");
		assertThat(updated.companyName()).isEqualTo("Công ty Phần mềm Mới");
		assertThat(updated.representativeName()).isEqualTo("Lê Giám Đốc");
		assertThat(updated.website()).isEqualTo("https://new.portal.local");
		assertThat(updated.description()).isEqualTo("Mô tả doanh nghiệp mới");
		assertThat(updated.taxCode()).isEqualTo("0100000001");
		verify(enterpriseRepository).save(enterprise);
	}

	@Test
	void updateProfileForAdminUpdatesDepartment() {
		Role adminRole = new Role("ADMIN", "Quản trị viên", null);
		User user = new User("admin@portal.local", "hash", "Admin", "0900000001", AccountStatus.ACTIVE, adminRole);
		ReflectionTestUtils.setField(user, "id", 1L);
		Administrator admin = new Administrator(user, "ADM001", "Phòng CNTT");

		when(userRepository.findById(1L)).thenReturn(Optional.of(user));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(administratorRepository.findById(1L)).thenReturn(Optional.of(admin));
		when(administratorRepository.save(any(Administrator.class))).thenAnswer(inv -> inv.getArgument(0));

		UserProfileResponse updated = profileService.updateProfile(1L, new UpdateProfileRequest("Quản trị viên Mới",
				"0900000099", null, null, null, null, "Trung tâm Chuyển đổi số"));

		assertThat(updated.fullName()).isEqualTo("Quản trị viên Mới");
		assertThat(updated.department()).isEqualTo("Trung tâm Chuyển đổi số");
		verify(administratorRepository).save(admin);
	}

	@Test
	void changePasswordVerifiesCurrentPasswordConfirmationAndEncodesNewPassword() {
		Role studentRole = new Role("STUDENT", "Sinh viên", null);
		User user = new User("student@portal.local", "old-hash", "SV", null, AccountStatus.ACTIVE, studentRole);
		when(userRepository.findById(4L)).thenReturn(Optional.of(user));

		// Wrong current password -> BAD_REQUEST
		when(passwordEncoder.matches("WrongOld@123", "old-hash")).thenReturn(false);
		assertThatThrownBy(() -> authService.changePassword(4L,
				new ChangePasswordRequest("WrongOld@123", "NewPortal@123", "NewPortal@123")))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
		assertThat(user.getPasswordHash()).isEqualTo("old-hash");

		// Mismatched confirmPassword -> BAD_REQUEST
		when(passwordEncoder.matches("Portal@123", "old-hash")).thenReturn(true);
		assertThatThrownBy(() -> authService.changePassword(4L,
				new ChangePasswordRequest("Portal@123", "NewPortal@123", "Different@123")))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);

		// Reusing current password -> BAD_REQUEST
		assertThatThrownBy(
				() -> authService.changePassword(4L, new ChangePasswordRequest("Portal@123", "Portal@123", null)))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);

		// Valid password change -> encodes and persists
		when(passwordEncoder.matches("NewPortal@123", "old-hash")).thenReturn(false);
		when(passwordEncoder.encode("NewPortal@123")).thenReturn("new-bcrypt-hash");

		authService.changePassword(4L, new ChangePasswordRequest("Portal@123", "NewPortal@123", "NewPortal@123"));

		assertThat(user.getPasswordHash()).isEqualTo("new-bcrypt-hash");
		verify(userRepository).save(user);
	}
}
