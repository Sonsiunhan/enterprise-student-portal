package com.ooad.portal.application.accountmanagement;

import com.ooad.portal.application.accountmanagement.dto.AuthResult;
import com.ooad.portal.application.accountmanagement.dto.AuthenticatedUserResponse;
import com.ooad.portal.application.accountmanagement.dto.LoginRequest;

/**
 * Public interface for authentication operations exposed by
 * {@code Application.AccountManagement} ([7] §2.1, UC01).
 *
 * @author @Sonsiunhan
 */
public interface IAuthentication {

	AuthResult login(LoginRequest request);

	void logout(String authorizationHeader);

	AuthenticatedUserResponse getCurrentUser(Long userId);
}
