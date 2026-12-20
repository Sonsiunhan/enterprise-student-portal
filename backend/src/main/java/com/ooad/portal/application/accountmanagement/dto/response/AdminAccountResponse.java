package com.ooad.portal.application.accountmanagement.dto.response;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import java.time.Instant;

/**
 * Immutable API response representing a user account for administrative search
 * and account management without exposing password hashes (UC05).
 *
 * @author Hieu
 */
public record AdminAccountResponse(Long id, String email, String fullName, String phone, String role, String roleName,
		AccountStatus status, int failedLoginAttempts, Instant lockedUntil, Instant lastActivityAt, Instant createdAt,
		Instant updatedAt) {

	public static AdminAccountResponse from(User user) {
		Role role = user.getRole();
		return new AdminAccountResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
				role != null ? role.getCode() : null, role != null ? role.getName() : null, user.getStatus(),
				user.getFailedLoginAttempts(), user.getLockedUntil(), user.getLastActivityAt(), user.getCreatedAt(),
				user.getUpdatedAt());
	}
}
