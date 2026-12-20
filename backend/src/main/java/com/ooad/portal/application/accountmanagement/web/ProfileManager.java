package com.ooad.portal.application.accountmanagement.web;

import com.ooad.portal.application.accountmanagement.IAccountAdministration;
import com.ooad.portal.application.accountmanagement.IAuthentication;
import com.ooad.portal.application.accountmanagement.dto.ChangePasswordRequest;
import com.ooad.portal.application.accountmanagement.dto.UpdateProfileRequest;
import com.ooad.portal.application.accountmanagement.dto.UserProfileResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling self-service user profile retrieval, profile
 * updates, and password changes ({@code [7]} {@code ProfileManager}, UC03).
 *
 * @author Hieu
 */
@RestController
@RequestMapping("/api/v1/profile")
public class ProfileManager {

	private final IAccountAdministration accountAdministration;
	private final IAuthentication authentication;

	public ProfileManager(IAccountAdministration accountAdministration, IAuthentication authentication) {
		this.accountAdministration = accountAdministration;
		this.authentication = authentication;
	}

	@GetMapping("/me")
	@PreAuthorize("hasAuthority('PROFILE_MANAGE')")
	public ApiResponse<UserProfileResponse> getMyProfile(@AuthenticationPrincipal PortalUserPrincipal principal) {
		return ApiResponse.ok("Lấy thông tin hồ sơ cá nhân thành công",
				accountAdministration.getProfile(principal.userId()));
	}

	@PutMapping("/me")
	@PreAuthorize("hasAuthority('PROFILE_MANAGE')")
	public ApiResponse<UserProfileResponse> updateMyProfile(@AuthenticationPrincipal PortalUserPrincipal principal,
			@Valid @RequestBody UpdateProfileRequest request) {
		return ApiResponse.ok("Cập nhật hồ sơ cá nhân thành công",
				accountAdministration.updateProfile(principal.userId(), request));
	}

	@PutMapping("/password")
	@PreAuthorize("hasAuthority('PROFILE_MANAGE')")
	public ApiResponse<Void> changePassword(@AuthenticationPrincipal PortalUserPrincipal principal,
			@Valid @RequestBody ChangePasswordRequest request) {
		authentication.changePassword(principal.userId(), request);
		return ApiResponse.ok("Đổi mật khẩu thành công", null);
	}
}
