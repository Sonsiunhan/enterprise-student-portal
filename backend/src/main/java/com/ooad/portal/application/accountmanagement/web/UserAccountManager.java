package com.ooad.portal.application.accountmanagement.web;

import com.ooad.portal.application.accountmanagement.IAccountAdministration;
import com.ooad.portal.application.accountmanagement.dto.request.AdminUpdateAccountRequest;
import com.ooad.portal.application.accountmanagement.dto.request.AdminUpdateAccountStatusRequest;
import com.ooad.portal.application.accountmanagement.dto.response.AdminAccountResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrative REST controller handling user account search, basic detail or
 * role updates, and lock/unlock operations ({@code [7]}
 * {@code UserAccountManager}, UC05).
 *
 * @author Hieu
 */
@RestController
@RequestMapping("/api/v1/admin/accounts")
public class UserAccountManager {

	private static final int MAX_PAGE_SIZE = 100;

	private final IAccountAdministration accountAdministration;

	public UserAccountManager(IAccountAdministration accountAdministration) {
		this.accountAdministration = accountAdministration;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public ApiResponse<PageResponse<AdminAccountResponse>> searchAccounts(
			@RequestParam(required = false) String keyword, @RequestParam(required = false) String role,
			@RequestParam(required = false) AccountStatus status, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
		return ApiResponse.ok("Lấy danh sách tài khoản người dùng thành công",
				accountAdministration.searchAccounts(keyword, role, status, PageRequest.of(safePage, safeSize)));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public ApiResponse<AdminAccountResponse> getAccountDetail(@PathVariable Long id) {
		return ApiResponse.ok("Lấy thông tin tài khoản thành công", accountAdministration.getAccountDetail(id));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public ApiResponse<AdminAccountResponse> updateAccount(@PathVariable Long id,
			@Valid @RequestBody AdminUpdateAccountRequest request,
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		return ApiResponse.ok("Cập nhật thông tin tài khoản thành công",
				accountAdministration.updateAccount(id, request, principal.userId()));
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasAuthority('USER_MANAGE')")
	public ApiResponse<AdminAccountResponse> updateAccountStatus(@PathVariable Long id,
			@Valid @RequestBody AdminUpdateAccountStatusRequest request,
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		String message = request.status() == AccountStatus.LOCKED
				? "Khóa tài khoản người dùng thành công"
				: "Mở khóa tài khoản người dùng thành công";
		return ApiResponse.ok(message, accountAdministration.updateAccountStatus(id, request, principal.userId()));
	}
}
