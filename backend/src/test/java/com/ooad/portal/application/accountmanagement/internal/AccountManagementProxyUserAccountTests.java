package com.ooad.portal.application.accountmanagement.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.accountmanagement.dto.request.AdminUpdateAccountRequest;
import com.ooad.portal.application.accountmanagement.dto.request.AdminUpdateAccountStatusRequest;
import com.ooad.portal.application.accountmanagement.dto.response.AdminAccountResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests verifying {@link UserAccountManagementService} UC05 account
 * search, update, self-lock guard, and last-active-admin protection.
 *
 * @author Hieu
 */
@ExtendWith(MockitoExtension.class)
class AccountManagementProxyUserAccountTests {

	@Mock
	private UserRepository userRepository;

	@Mock
	private RoleRepository roleRepository;

	private UserAccountManagementService service;

	@BeforeEach
	void setUp() {
		service = new UserAccountManagementService(userRepository, roleRepository);
	}

	@Test
	void searchAccountsTrimsFiltersAndMapsPaginatedResults() {
		Role studentRole = new Role("STUDENT", "Sinh viên", null);
		User student = new User("student@portal.local", "hash", "Nguyễn Sinh Viên", "0900000004", AccountStatus.ACTIVE,
				studentRole);
		ReflectionTestUtils.setField(student, "id", 4L);

		PageRequest pageable = PageRequest.of(0, 10);
		when(userRepository.searchAccounts("sinh viên", "STUDENT", AccountStatus.ACTIVE, pageable))
				.thenReturn(new PageImpl<>(List.of(student), pageable, 1));

		PageResponse<AdminAccountResponse> page = service.searchAccounts("  sinh viên  ", " STUDENT ",
				AccountStatus.ACTIVE, pageable);

		assertThat(page.totalElements()).isEqualTo(1);
		assertThat(page.items()).hasSize(1);
		assertThat(page.items().get(0).email()).isEqualTo("student@portal.local");
		assertThat(page.items().get(0).role()).isEqualTo("STUDENT");
	}

	@Test
	void updateAccountStatusBlocksSelfLockAndLastActiveAdminLock() {
		Role adminRole = new Role("ADMIN", "Quản trị viên", null);
		User admin1 = new User("admin@portal.local", "hash", "Admin 1", null, AccountStatus.ACTIVE, adminRole);
		ReflectionTestUtils.setField(admin1, "id", 1L);
		User admin2 = new User("admin2@portal.local", "hash", "Admin 2", null, AccountStatus.ACTIVE, adminRole);
		ReflectionTestUtils.setField(admin2, "id", 2L);

		when(userRepository.findWithRoleById(1L)).thenReturn(Optional.of(admin1));
		when(userRepository.findWithRoleById(2L)).thenReturn(Optional.of(admin2));

		// Self-lock blocked
		assertThatThrownBy(
				() -> service.updateAccountStatus(1L, new AdminUpdateAccountStatusRequest(AccountStatus.LOCKED), 1L))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);

		// Last active admin lock blocked when count <= 1
		when(userRepository.countByRole_CodeAndStatus("ADMIN", AccountStatus.ACTIVE)).thenReturn(1L);
		assertThatThrownBy(
				() -> service.updateAccountStatus(2L, new AdminUpdateAccountStatusRequest(AccountStatus.LOCKED), 1L))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);

		// Rejects PENDING_VERIFICATION as lock/unlock target
		assertThatThrownBy(() -> service.updateAccountStatus(2L,
				new AdminUpdateAccountStatusRequest(AccountStatus.PENDING_VERIFICATION), 1L))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);

		verify(userRepository, never()).save(any());
	}

	@Test
	void lockAndUnlockAccountUpdatesStatusAndClearsTemporaryLockoutOnUnlock() {
		Role studentRole = new Role("STUDENT", "Sinh viên", null);
		User student = new User("student@portal.local", "hash", "Sinh viên", null, AccountStatus.ACTIVE, studentRole);
		ReflectionTestUtils.setField(student, "id", 4L);
		for (int i = 0; i < 5; i++) {
			student.recordFailedLogin(Instant.now());
		}

		when(userRepository.findWithRoleById(4L)).thenReturn(Optional.of(student));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

		AdminAccountResponse locked = service.updateAccountStatus(4L,
				new AdminUpdateAccountStatusRequest(AccountStatus.LOCKED), 1L);
		assertThat(locked.status()).isEqualTo(AccountStatus.LOCKED);

		AdminAccountResponse unlocked = service.updateAccountStatus(4L,
				new AdminUpdateAccountStatusRequest(AccountStatus.ACTIVE), 1L);
		assertThat(unlocked.status()).isEqualTo(AccountStatus.ACTIVE);
		assertThat(unlocked.failedLoginAttempts()).isZero();
		assertThat(unlocked.lockedUntil()).isNull();
	}

	@Test
	void updateAccountUpdatesDetailsAndBlocksSelfDemotionFromAdmin() {
		Role adminRole = new Role("ADMIN", "Quản trị viên", null);
		Role lecturerRole = new Role("LECTURER", "Giảng viên", null);
		User admin = new User("admin@portal.local", "hash", "Admin", null, AccountStatus.ACTIVE, adminRole);
		ReflectionTestUtils.setField(admin, "id", 1L);
		User user = new User("user@portal.local", "hash", "User Cũ", null, AccountStatus.ACTIVE,
				new Role("STUDENT", "SV", null));
		ReflectionTestUtils.setField(user, "id", 5L);

		when(userRepository.findWithRoleById(1L)).thenReturn(Optional.of(admin));
		assertThatThrownBy(
				() -> service.updateAccount(1L, new AdminUpdateAccountRequest("Admin", null, "LECTURER"), 1L))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);

		when(userRepository.findWithRoleById(5L)).thenReturn(Optional.of(user));
		when(roleRepository.findByCode("LECTURER")).thenReturn(Optional.of(lecturerRole));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

		AdminAccountResponse updated = service.updateAccount(5L,
				new AdminUpdateAccountRequest("  Nguyễn Giảng Viên Mới  ", "0912345678", "lecturer"), 1L);

		assertThat(updated.fullName()).isEqualTo("Nguyễn Giảng Viên Mới");
		assertThat(updated.phone()).isEqualTo("0912345678");
		assertThat(updated.role()).isEqualTo("LECTURER");
	}
}
