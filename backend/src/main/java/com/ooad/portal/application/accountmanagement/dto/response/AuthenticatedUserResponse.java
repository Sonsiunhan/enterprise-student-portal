package com.ooad.portal.application.accountmanagement.dto.response;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import java.util.List;

/**
 * Immutable summary of the currently authenticated user without exposing
 * password hashes (UC01).
 *
 * @author @Sonsiunhan
 */
public record AuthenticatedUserResponse(Long id, String email, String fullName, String phone, String role,
		AccountStatus status, List<String> permissions) {

	public AuthenticatedUserResponse {
		permissions = permissions == null ? List.of() : List.copyOf(permissions);
	}
}
