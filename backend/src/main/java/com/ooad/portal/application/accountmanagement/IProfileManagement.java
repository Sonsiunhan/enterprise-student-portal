package com.ooad.portal.application.accountmanagement;

import com.ooad.portal.application.accountmanagement.dto.request.UpdateProfileRequest;
import com.ooad.portal.application.accountmanagement.dto.response.UserProfileResponse;

/**
 * Subsystem contract for self-service user profile retrieval and updates
 * ({@code [7]} {@code IProfileManagement}, UC03).
 *
 * @author @Sonsiunhan
 */
public interface IProfileManagement {

	/**
	 * Retrieves the full role-aware profile of the specified user without exposing
	 * password hashes (UC03).
	 *
	 * @author Hieu
	 */
	UserProfileResponse getProfile(Long userId);

	/**
	 * Updates personal contact details and role-allowed profile fields for the
	 * specified user (UC03).
	 *
	 * @author Hieu
	 */
	UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request);
}
