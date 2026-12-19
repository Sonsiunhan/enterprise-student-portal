package com.ooad.portal.application.accountmanagement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.accountmanagement.dto.AuthResult;
import com.ooad.portal.application.accountmanagement.dto.LoginRequest;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.JwtProperties;
import com.ooad.portal.common.security.JwtTokenService;
import com.ooad.portal.common.security.TokenRevocationStore;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.EnterpriseRepository;
import com.ooad.portal.persistence.repository.FileMetadataRepository;
import com.ooad.portal.persistence.repository.PermissionRepository;
import com.ooad.portal.persistence.repository.RoleRepository;
import com.ooad.portal.persistence.repository.UserRepository;
import com.ooad.portal.services.notification.INotificationService;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Unit tests verifying {@link AccountManagementProxy} login, lockout,
 * verification status, and logout revocation rules.
 *
 * @author @Sonsiunhan
 */
@ExtendWith(MockitoExtension.class)
class AccountManagementProxyTests {

	@Mock
	private UserRepository userRepository;

	@Mock
	private RoleRepository roleRepository;

	@Mock
	private PermissionRepository permissionRepository;

	@Mock
	private EnterpriseRepository enterpriseRepository;

	@Mock
	private FileMetadataRepository fileMetadataRepository;

	@Mock
	private INotificationService notificationService;

	@Mock
	private PasswordEncoder passwordEncoder;

	private JwtTokenService jwtTokenService;
	private TokenRevocationStore revocationStore;
	private AccountManagementProxy proxy;

	@BeforeEach
	void setUp() {
		jwtTokenService = new JwtTokenService(
				new JwtProperties("unit-test-secret-key-at-least-32-bytes-long-for-hs256!", 3600_000L, 60L));
		revocationStore = new TokenRevocationStore();
		proxy = new AccountManagementProxy(userRepository, roleRepository, permissionRepository, enterpriseRepository,
				fileMetadataRepository, notificationService, passwordEncoder, jwtTokenService, revocationStore);
	}

	@Test
	void loginSucceedsAndReturnsJwtAndPermissions() {
		Role role = new Role("ADMIN", "Admin", "Admin");
		role.replacePermissions(Set.of(new Permission("USER_MANAGE", "Manage", "ACCOUNT", null)));
		User user = new User("admin@portal.local", "bcrypt-hash", "Admin", null, AccountStatus.ACTIVE, role);

		when(userRepository.findByEmailIgnoreCase("admin@portal.local")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("Portal@123", "bcrypt-hash")).thenReturn(true);

		AuthResult result = proxy.login(new LoginRequest("admin@portal.local", "Portal@123"));

		assertThat(result.accessToken()).isNotBlank();
		assertThat(result.tokenType()).isEqualTo("Bearer");
		assertThat(result.user().role()).isEqualTo("ADMIN");
		assertThat(result.user().permissions()).containsExactly("USER_MANAGE");
		verify(userRepository).save(user);
	}

	@Test
	void fifthConsecutiveFailedLoginTriggersTemporaryLockout() {
		Role role = new Role("STUDENT", "Student", "Student");
		User user = new User("sv@portal.local", "bcrypt-hash", "Student", null, AccountStatus.ACTIVE, role);

		when(userRepository.findByEmailIgnoreCase("sv@portal.local")).thenReturn(Optional.of(user));
		when(passwordEncoder.matches(eq("wrong"), eq("bcrypt-hash"))).thenReturn(false);

		for (int i = 0; i < 4; i++) {
			assertThatThrownBy(() -> proxy.login(new LoginRequest("sv@portal.local", "wrong")))
					.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
					.isEqualTo(ErrorCode.UNAUTHORIZED);
		}

		assertThatThrownBy(() -> proxy.login(new LoginRequest("sv@portal.local", "wrong")))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.ACCOUNT_LOCKED);
		assertThat(user.isLocked(Instant.now())).isTrue();
	}

	@Test
	void pendingVerificationAccountIsRejectedWithForbidden() {
		Role role = new Role("ENTERPRISE", "Enterprise", "Enterprise");
		User user = new User("new@corp.vn", "hash", "Corp", null, AccountStatus.PENDING_VERIFICATION, role);
		when(userRepository.findByEmailIgnoreCase("new@corp.vn")).thenReturn(Optional.of(user));

		assertThatThrownBy(() -> proxy.login(new LoginRequest("new@corp.vn", "Portal@123")))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.FORBIDDEN);
	}

	@Test
	void logoutRevokesValidBearerToken() {
		String token = jwtTokenService.generateAccessToken(10L, "admin@portal.local", "ADMIN", Instant.now());
		JwtTokenService.ParsedToken parsed = jwtTokenService.parseToken(token).orElseThrow();

		proxy.logout("Bearer " + token);

		assertThat(revocationStore.isRevoked(parsed.jti(), Instant.now())).isTrue();
	}
}
