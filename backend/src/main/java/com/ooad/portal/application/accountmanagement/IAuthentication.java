package com.ooad.portal.application.accountmanagement;

import com.ooad.portal.application.accountmanagement.dto.request.ChangePasswordRequest;
import com.ooad.portal.application.accountmanagement.dto.request.LoginRequest;
import com.ooad.portal.application.accountmanagement.dto.response.AuthResult;
import com.ooad.portal.application.accountmanagement.dto.response.AuthenticatedUserResponse;

/**
 * Public interface for authentication operations exposed by
 * {@code Application.AccountManagement} ([7] §2.1, UC01, UC03).
 *
 * @author @Sonsiunhan
 */
public interface IAuthentication {

	AuthResult login(LoginRequest request);

	void logout(String authorizationHeader);

	AuthenticatedUserResponse getCurrentUser(Long userId);

	/**
	 * Verifies the user's current password and updates their password hash using
	 * {@code PasswordEncoder} (UC03).
	 *
	 * @author Hieu
	 */
	void changePassword(Long userId, ChangePasswordRequest request);
}
