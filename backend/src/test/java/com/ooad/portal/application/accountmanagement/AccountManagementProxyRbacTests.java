package com.ooad.portal.application.accountmanagement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.accountmanagement.dto.PermissionResponse;
import com.ooad.portal.application.accountmanagement.dto.RoleWithPermissionsResponse;
import com.ooad.portal.application.accountmanagement.dto.UpdateRolePermissionsRequest;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.JwtProperties;
import com.ooad.portal.common.security.JwtTokenService;
import com.ooad.portal.common.security.TokenRevocationStore;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.persistence.repository.EnterpriseRepository;
import com.ooad.portal.persistence.repository.FileMetadataRepository;
import com.ooad.portal.persistence.repository.PermissionRepository;
import com.ooad.portal.persistence.repository.RoleRepository;
import com.ooad.portal.persistence.repository.UserRepository;
import com.ooad.portal.services.notification.INotificationService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Unit tests verifying {@link AccountManagementProxy} RBAC administration logic
 * including Admin minimum-privilege protection (UC06).
 *
 * @author @Sonsiunhan
 */
@ExtendWith(MockitoExtension.class)
class AccountManagementProxyRbacTests {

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

	private AccountManagementProxy proxy;

	@BeforeEach
	void setUp() {
		JwtTokenService jwtTokenService = new JwtTokenService(
				new JwtProperties("unit-test-secret-key-at-least-32-bytes-long-for-hs256!", 3600_000L, 60L));
		proxy = new AccountManagementProxy(userRepository, roleRepository, permissionRepository, enterpriseRepository,
				fileMetadataRepository, notificationService, passwordEncoder, jwtTokenService,
				new TokenRevocationStore());
	}

	@Test
	void updatesStudentRolePermissionsSuccessfully() {
		Role studentRole = new Role("STUDENT", "Sinh viên", "Vai trò sinh viên");
		Permission profilePerm = new Permission("PROFILE_MANAGE", "Quản lý hồ sơ", "ACCOUNT", null);
		Permission groupPerm = new Permission("GROUP_MANAGE", "Quản lý nhóm", "DELIVERY", null);

		when(roleRepository.findWithPermissionsById(4L)).thenReturn(Optional.of(studentRole));
		when(permissionRepository.findAllByIdIn(Set.of(1L, 2L))).thenReturn(List.of(profilePerm, groupPerm));
		when(roleRepository.save(any(Role.class))).thenAnswer(inv -> inv.getArgument(0));

		RoleWithPermissionsResponse response = proxy.updateRolePermissions(4L,
				new UpdateRolePermissionsRequest(List.of(1L, 2L, 2L)));

		assertThat(response.code()).isEqualTo("STUDENT");
		assertThat(response.permissions()).extracting(PermissionResponse::code).containsExactly("PROFILE_MANAGE",
				"GROUP_MANAGE");
		verify(roleRepository).save(studentRole);
	}

	@Test
	void blocksRemovingProtectedMinimumPermissionsFromAdminRole() {
		Role adminRole = new Role("ADMIN", "Quản trị viên", "Admin");
		Permission profilePerm = new Permission("PROFILE_MANAGE", "Quản lý hồ sơ", "ACCOUNT", null);
		Permission userPerm = new Permission("USER_MANAGE", "Quản lý tài khoản", "ACCOUNT", null);

		when(roleRepository.findWithPermissionsById(1L)).thenReturn(Optional.of(adminRole));
		when(permissionRepository.findAllByIdIn(Set.of(1L, 2L))).thenReturn(List.of(profilePerm, userPerm));

		assertThatThrownBy(() -> proxy.updateRolePermissions(1L, new UpdateRolePermissionsRequest(List.of(1L, 2L))))
				.isInstanceOf(BusinessException.class).hasMessageContaining("RBAC_MANAGE").extracting("errorCode")
				.isEqualTo(ErrorCode.BAD_REQUEST);

		verify(roleRepository, never()).save(any());
	}

	@Test
	void allowsUpdatingAdminRoleWhenProtectedMinimumPermissionsAreRetained() {
		Role adminRole = new Role("ADMIN", "Quản trị viên", "Admin");
		Permission profilePerm = new Permission("PROFILE_MANAGE", "Quản lý hồ sơ", "ACCOUNT", null);
		Permission userPerm = new Permission("USER_MANAGE", "Quản lý tài khoản", "ACCOUNT", null);
		Permission rbacPerm = new Permission("RBAC_MANAGE", "Quản lý RBAC", "ACCOUNT", null);

		when(roleRepository.findWithPermissionsById(1L)).thenReturn(Optional.of(adminRole));
		when(permissionRepository.findAllByIdIn(Set.of(1L, 2L, 3L)))
				.thenReturn(List.of(profilePerm, userPerm, rbacPerm));
		when(roleRepository.save(any(Role.class))).thenAnswer(inv -> inv.getArgument(0));

		RoleWithPermissionsResponse response = proxy.updateRolePermissions(1L,
				new UpdateRolePermissionsRequest(List.of(1L, 2L, 3L)));

		assertThat(response.permissions()).extracting(PermissionResponse::code).containsExactly("PROFILE_MANAGE",
				"RBAC_MANAGE", "USER_MANAGE");
		verify(roleRepository).save(adminRole);
	}

	@Test
	void rejectsUnknownRoleOrUnknownPermissionIds() {
		when(roleRepository.findWithPermissionsById(999L)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> proxy.updateRolePermissions(999L, new UpdateRolePermissionsRequest(List.of(1L))))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);

		Role lecturerRole = new Role("LECTURER", "Giảng viên", "Lecturer");
		when(roleRepository.findWithPermissionsById(3L)).thenReturn(Optional.of(lecturerRole));
		when(permissionRepository.findAllByIdIn(Set.of(1L, 999L)))
				.thenReturn(List.of(new Permission("PROFILE_MANAGE", "Hồ sơ", "ACCOUNT", null)));

		assertThatThrownBy(() -> proxy.updateRolePermissions(3L, new UpdateRolePermissionsRequest(List.of(1L, 999L))))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
		verify(roleRepository, never()).save(any());
	}
}
