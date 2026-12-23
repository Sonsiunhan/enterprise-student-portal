package com.ooad.portal.application.accountmanagement.internal;

import com.ooad.portal.application.accountmanagement.dto.request.ChangePasswordRequest;
import com.ooad.portal.application.accountmanagement.dto.request.LoginRequest;
import com.ooad.portal.application.accountmanagement.dto.response.AuthResult;
import com.ooad.portal.application.accountmanagement.dto.response.AuthenticatedUserResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.JwtTokenService;
import com.ooad.portal.common.security.TokenRevocationStore;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling authentication, lockout policy,
 * token revocation, and current-session lookup (UC01, P1-04). External callers
 * MUST go through {@link IAuthentication}.
 *
 * @author @Sonsiunhan
 */
@Service
class AuthenticationService {

	private static final String BEARER_PREFIX = "Bearer ";
	private static final String INVALID_CREDENTIALS_MSG = "Email hoặc mật khẩu không chính xác";

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenService jwtTokenService;
	private final TokenRevocationStore revocationStore;

	AuthenticationService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder,
			JwtTokenService jwtTokenService, TokenRevocationStore revocationStore) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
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
	@Transactional(noRollbackFor = BusinessException.class)
	AuthResult login(LoginRequest request) {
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
			if (user.getId() != null) {
				int updated = userRepository.incrementFailedLoginAtomically(user.getId(),
						User.MAX_FAILED_LOGIN_ATTEMPTS, now.plus(User.LOCKOUT_DURATION));
				if (updated > 0) {
					user = userRepository.findById(user.getId()).orElse(user);
				} else {
					user.recordFailedLogin(now);
					userRepository.save(user);
				}
			} else {
				user.recordFailedLogin(now);
				userRepository.save(user);
			}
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
	void logout(String authorizationHeader) {
		if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
			return;
		}
		String rawToken = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
		jwtTokenService.parseToken(rawToken)
				.ifPresent(parsed -> revocationStore.revoke(parsed.jti(), parsed.expiresAt()));
	}

	@Transactional(readOnly = true)
	AuthenticatedUserResponse getCurrentUser(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản người dùng"));
		Role role = loadRoleWithPermissions(user);
		return toUserResponse(user, role.getCode(), extractPermissionCodes(role));
	}

	/**
	 * Verifies the user's current password, validates confirmation and non-reuse,
	 * and stores the newly encoded BCrypt password hash (UC03).
	 *
	 * @author Hieu
	 */
	@Transactional
	void changePassword(Long userId, ChangePasswordRequest request) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản người dùng"));

		if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mật khẩu hiện tại không chính xác");
		}
		if (request.confirmPassword() != null && !request.newPassword().equals(request.confirmPassword())) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Xác nhận mật khẩu mới không khớp");
		}
		if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mật khẩu mới không được trùng với mật khẩu hiện tại");
		}

		user.changePasswordHash(passwordEncoder.encode(request.newPassword()));
		userRepository.save(user);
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
