package com.ooad.portal.application.accountmanagement.internal;

import com.ooad.portal.application.accountmanagement.IAccountAdministration;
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
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling administrative account search,
 * basic detail/role updates, and lock/unlock operations while preventing
 * self-lockout and last-admin lockout (UC05). External callers MUST go through
 * {@link IAccountAdministration}.
 *
 * @author Hieu
 */
@Service
class UserAccountManagementService {

	private static final String ADMIN_ROLE_CODE = "ADMIN";

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;

	UserAccountManagementService(UserRepository userRepository, RoleRepository roleRepository) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
	}

	@Transactional(readOnly = true)
	PageResponse<AdminAccountResponse> searchAccounts(String keyword, String roleCode, AccountStatus status,
			Pageable pageable) {
		String cleanKeyword = trimToNull(keyword);
		String cleanRoleCode = trimToNull(roleCode);
		Page<AdminAccountResponse> page = userRepository.searchAccounts(cleanKeyword, cleanRoleCode, status, pageable)
				.map(AdminAccountResponse::from);
		return PageResponse.from(page);
	}

	@Transactional(readOnly = true)
	AdminAccountResponse getAccountDetail(Long accountId) {
		User user = loadUserWithRole(accountId);
		return AdminAccountResponse.from(user);
	}

	/**
	 * Updates basic user details and optionally reassigns their role while
	 * protecting against self-demotion and removing the last active administrator
	 * (UC05).
	 *
	 * @author Hieu
	 */
	@Transactional
	AdminAccountResponse updateAccount(Long accountId, AdminUpdateAccountRequest request, Long adminUserId) {
		User user = loadUserWithRole(accountId);
		String requestedRoleCode = trimToNull(request.role());

		if (requestedRoleCode != null) {
			String normalizedRoleCode = requestedRoleCode.toUpperCase(Locale.ROOT);
			Role currentRole = user.getRole();
			if (!normalizedRoleCode.equals(currentRole.getCode())) {
				if (accountId.equals(adminUserId) && ADMIN_ROLE_CODE.equals(currentRole.getCode())) {
					throw new BusinessException(ErrorCode.BAD_REQUEST,
							"Không thể tự thay đổi vai trò Quản trị viên của chính tài khoản đang đăng nhập");
				}
				if (ADMIN_ROLE_CODE.equals(currentRole.getCode()) && user.getStatus() == AccountStatus.ACTIVE
						&& userRepository.countByRole_CodeAndStatus(ADMIN_ROLE_CODE, AccountStatus.ACTIVE) <= 1) {
					throw new BusinessException(ErrorCode.BAD_REQUEST,
							"Không thể thay đổi vai trò của tài khoản Quản trị viên hoạt động cuối cùng");
				}
				Role targetRole = roleRepository.findByCode(normalizedRoleCode)
						.orElseThrow(() -> new BusinessException(ErrorCode.BAD_REQUEST,
								"Vai trò '" + normalizedRoleCode + "' không tồn tại trong hệ thống"));
				user.changeRole(targetRole);
			}
		}

		user.updateProfile(request.fullName().trim(), trimToNull(request.phone()));
		User saved = userRepository.save(user);
		return AdminAccountResponse.from(saved);
	}

	/**
	 * Locks or unlocks a user account. Prevents administrators from locking their
	 * own active account or locking the last active administrator, and immediately
	 * invalidates active sessions upon lock (UC05, [2] §3.5.2).
	 *
	 * @author Hieu
	 */
	@Transactional
	AdminAccountResponse updateAccountStatus(Long accountId, AdminUpdateAccountStatusRequest request,
			Long adminUserId) {
		AccountStatus targetStatus = request.status();
		if (targetStatus != AccountStatus.ACTIVE && targetStatus != AccountStatus.LOCKED) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Chỉ hỗ trợ chuyển trạng thái Khóa (LOCKED) hoặc Mở khóa (ACTIVE)");
		}

		User user = loadUserWithRole(accountId);
		if (targetStatus == AccountStatus.LOCKED) {
			if (accountId.equals(adminUserId)) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Không thể tự khóa chính tài khoản Quản trị viên đang đăng nhập");
			}
			if (ADMIN_ROLE_CODE.equals(user.getRole().getCode()) && user.getStatus() == AccountStatus.ACTIVE
					&& userRepository.countByRole_CodeAndStatus(ADMIN_ROLE_CODE, AccountStatus.ACTIVE) <= 1) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Không thể khóa tài khoản Quản trị viên hoạt động cuối cùng");
			}
			user.changeStatus(AccountStatus.LOCKED);
		} else {
			user.changeStatus(AccountStatus.ACTIVE);
			user.resetFailedLogins(Instant.now());
		}

		User saved = userRepository.save(user);
		return AdminAccountResponse.from(saved);
	}

	private User loadUserWithRole(Long accountId) {
		return userRepository.findWithRoleById(accountId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản người dùng"));
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
