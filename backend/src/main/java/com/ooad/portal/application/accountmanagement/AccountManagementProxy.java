package com.ooad.portal.application.accountmanagement;

import com.ooad.portal.application.accountmanagement.dto.AuthResult;
import com.ooad.portal.application.accountmanagement.dto.AuthenticatedUserResponse;
import com.ooad.portal.application.accountmanagement.dto.LoginRequest;
import com.ooad.portal.application.accountmanagement.dto.PermissionResponse;
import com.ooad.portal.application.accountmanagement.dto.RoleWithPermissionsResponse;
import com.ooad.portal.application.accountmanagement.dto.UpdateRolePermissionsRequest;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.JwtTokenService;
import com.ooad.portal.common.security.TokenRevocationStore;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.PermissionRepository;
import com.ooad.portal.persistence.repository.RoleRepository;
import com.ooad.portal.persistence.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Subsystem proxy implementing {@link IAuthentication} and
 * {@link IAccountAdministration} for {@code Application.AccountManagement} ([7]
 * §2.1, [8] §2.3.1, P0-03, UC06).
 *
 * @author @Sonsiunhan
 */
@Service
public class AccountManagementProxy implements IAuthentication, IAccountAdministration {

	private static final String BEARER_PREFIX = "Bearer ";
	private static final String INVALID_CREDENTIALS_MSG = "Email hoặc mật khẩu không chính xác";
	private static final String ADMIN_ROLE_CODE = "ADMIN";
	static final Set<String> PROTECTED_ADMIN_PERMISSIONS = Set.of("RBAC_MANAGE", "USER_MANAGE", "PROFILE_MANAGE");

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PermissionRepository permissionRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenService jwtTokenService;
	private final TokenRevocationStore revocationStore;

	public AccountManagementProxy(UserRepository userRepository, RoleRepository roleRepository,
			PermissionRepository permissionRepository, PasswordEncoder passwordEncoder, JwtTokenService jwtTokenService,
			TokenRevocationStore revocationStore) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.permissionRepository = permissionRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtTokenService = jwtTokenService;
		this.revocationStore = revocationStore;
	}

	/**
	 * Authenticates a user, enforces 5-failure 15-minute lockout policy, and issues
	 * a signed JWT access token (UC01, P1-04).
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional(noRollbackFor = BusinessException.class)
	public AuthResult login(LoginRequest request) {
		User user = userRepository.findByEmailIgnoreCase(request.email().trim())
				.orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, INVALID_CREDENTIALS_MSG));

		Instant now = Instant.now();
		if (user.getStatus() == AccountStatus.PENDING_VERIFICATION) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Tài khoản đang chờ Quản trị viên xác minh");
		}
		if (user.isLocked(now)) {
			throw new BusinessException(ErrorCode.ACCOUNT_LOCKED, "Tài khoản đang tạm khóa. Vui lòng thử lại sau");
		}

		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			user.recordFailedLogin(now);
			userRepository.save(user);
			if (user.isLocked(now)) {
				throw new BusinessException(ErrorCode.ACCOUNT_LOCKED,
						"Đăng nhập sai 5 lần liên tiếp. Tài khoản bị khóa tạm 15 phút");
			}
			throw new BusinessException(ErrorCode.UNAUTHORIZED, INVALID_CREDENTIALS_MSG);
		}

		user.resetFailedLogins(now);
		userRepository.save(user);

		Role role = loadRoleWithPermissions(user);
		List<String> permissions = extractPermissionCodes(role);
		String accessToken = jwtTokenService.generateAccessToken(user.getId(), user.getEmail(), role.getCode(), now);

		return new AuthResult(accessToken, "Bearer", jwtTokenService.getExpirationSeconds(),
				toUserResponse(user, role.getCode(), permissions));
	}

	/**
	 * Revokes the caller's Bearer token so it cannot be reused after logout.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	public void logout(String authorizationHeader) {
		if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
			return;
		}
		String rawToken = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
		jwtTokenService.parseToken(rawToken)
				.ifPresent(parsed -> revocationStore.revoke(parsed.jti(), parsed.expiresAt()));
	}

	@Override
	@Transactional(readOnly = true)
	public AuthenticatedUserResponse getCurrentUser(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản người dùng"));
		Role role = loadRoleWithPermissions(user);
		return toUserResponse(user, role.getCode(), extractPermissionCodes(role));
	}

	@Override
	@Transactional(readOnly = true)
	public List<RoleWithPermissionsResponse> getAllRolesWithPermissions() {
		return roleRepository.findAllByOrderByIdAsc().stream().map(RoleWithPermissionsResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<PermissionResponse> getAllPermissions() {
		return permissionRepository.findAllByOrderByModuleAscCodeAsc().stream().map(PermissionResponse::from).toList();
	}

	/**
	 * Replaces the permission set assigned to a role while preventing removal of
	 * minimum administrative permissions from {@code ADMIN} (UC06).
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional
	public RoleWithPermissionsResponse updateRolePermissions(Long roleId, UpdateRolePermissionsRequest request) {
		Role role = roleRepository.findWithPermissionsById(roleId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy vai trò yêu cầu"));

		Set<Long> requestedIds = Set.copyOf(request.permissionIds());
		List<Permission> foundPermissions = requestedIds.isEmpty()
				? List.of()
				: permissionRepository.findAllByIdIn(requestedIds);

		if (foundPermissions.size() != requestedIds.size()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Danh sách quyền chứa mã quyền không tồn tại");
		}

		if (ADMIN_ROLE_CODE.equals(role.getCode())) {
			Set<String> updatedCodes = foundPermissions.stream().map(Permission::getCode).collect(Collectors.toSet());
			List<String> missingProtected = PROTECTED_ADMIN_PERMISSIONS.stream()
					.filter(code -> !updatedCodes.contains(code)).sorted().toList();
			if (!missingProtected.isEmpty()) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Không thể gỡ bỏ quyền quản trị tối thiểu của vai trò Quản trị viên: "
								+ String.join(", ", missingProtected));
			}
		}

		role.replacePermissions(Set.copyOf(foundPermissions));
		Role saved = roleRepository.save(role);
		return RoleWithPermissionsResponse.from(saved);
	}

	private Role loadRoleWithPermissions(User user) {
		Long roleId = user.getRole().getId();
		if (roleId == null) {
			return user.getRole();
		}
		return roleRepository.findWithPermissionsById(roleId).orElse(user.getRole());
	}

	private List<String> extractPermissionCodes(Role role) {
		return role.getPermissions().stream().map(Permission::getCode).sorted().toList();
	}

	private AuthenticatedUserResponse toUserResponse(User user, String roleCode, List<String> permissions) {
		return new AuthenticatedUserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
				roleCode, user.getStatus(), permissions);
	}
}
