package com.ooad.portal.application.accountmanagement.web;

import com.ooad.portal.application.accountmanagement.IAccountAdministration;
import com.ooad.portal.application.accountmanagement.dto.request.EnterpriseVerificationRequest;
import com.ooad.portal.application.accountmanagement.dto.response.EnterpriseProfileResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administrative REST handler for reviewing and verifying enterprise profiles
 * ({@code [7]} {@code BusinessVerificationHandler}, UC04).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/admin/enterprises")
public class BusinessVerificationHandler {

	private static final int MAX_PAGE_SIZE = 100;

	private final IAccountAdministration accountAdministration;

	public BusinessVerificationHandler(IAccountAdministration accountAdministration) {
		this.accountAdministration = accountAdministration;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('ENTERPRISE_VERIFY')")
	public ApiResponse<PageResponse<EnterpriseProfileResponse>> listEnterprises(
			@RequestParam(required = false) EnterpriseVerificationStatus status,
			@RequestParam(required = false) String keyword, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
		return ApiResponse.ok("Lấy danh sách hồ sơ doanh nghiệp thành công",
				accountAdministration.listEnterprises(status, keyword, PageRequest.of(safePage, safeSize)));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('ENTERPRISE_VERIFY')")
	public ApiResponse<EnterpriseProfileResponse> getEnterpriseDetail(@PathVariable Long id) {
		return ApiResponse.ok("Lấy chi tiết hồ sơ doanh nghiệp thành công",
				accountAdministration.getEnterpriseDetail(id));
	}

	@PatchMapping("/{id}/verify")
	@PreAuthorize("hasAuthority('ENTERPRISE_VERIFY')")
	public ApiResponse<EnterpriseProfileResponse> verifyEnterprise(@PathVariable Long id,
			@Valid @RequestBody EnterpriseVerificationRequest request,
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		return ApiResponse.ok("Cập nhật kết quả xác minh doanh nghiệp thành công",
				accountAdministration.verifyEnterprise(id, request, principal.userId()));
	}
}
