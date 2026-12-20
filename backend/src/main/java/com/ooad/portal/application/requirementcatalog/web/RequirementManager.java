package com.ooad.portal.application.requirementcatalog.web;

import com.ooad.portal.application.requirementcatalog.IRequirementCatalog;
import com.ooad.portal.application.requirementcatalog.dto.request.CreateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.UpdateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.UpdateRequirementStatusRequest;
import com.ooad.portal.application.requirementcatalog.dto.response.EnterpriseRequirementResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling enterprise project requirement and template
 * milestone CRUD operations ({@code [7]} {@code RequirementManager}, UC09).
 *
 * @author Hieu
 */
@RestController
@RequestMapping("/api/v1/enterprise/requirements")
public class RequirementManager {

	private static final int MAX_PAGE_SIZE = 100;

	private final IRequirementCatalog requirementCatalog;

	public RequirementManager(IRequirementCatalog requirementCatalog) {
		this.requirementCatalog = requirementCatalog;
	}

	@PostMapping
	@PreAuthorize("hasAuthority('REQUIREMENT_MANAGE')")
	public ResponseEntity<ApiResponse<EnterpriseRequirementResponse>> createRequirement(
			@AuthenticationPrincipal PortalUserPrincipal principal,
			@Valid @RequestBody CreateRequirementRequest request) {
		EnterpriseRequirementResponse created = requirementCatalog.createRequirement(principal.userId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Tạo yêu cầu dự án thành công", created));
	}

	@GetMapping
	@PreAuthorize("hasAuthority('REQUIREMENT_MANAGE')")
	public ApiResponse<PageResponse<EnterpriseRequirementResponse>> listMyRequirements(
			@AuthenticationPrincipal PortalUserPrincipal principal,
			@RequestParam(required = false) RequirementStatus status, @RequestParam(required = false) String keyword,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
		return ApiResponse.ok("Lấy danh sách yêu cầu dự án của doanh nghiệp thành công", requirementCatalog
				.listEnterpriseRequirements(principal.userId(), status, keyword, PageRequest.of(safePage, safeSize)));
	}

	@GetMapping("/{id}")
	@PreAuthorize("hasAuthority('REQUIREMENT_MANAGE')")
	public ApiResponse<EnterpriseRequirementResponse> getMyRequirement(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long id) {
		return ApiResponse.ok("Lấy chi tiết yêu cầu dự án thành công",
				requirementCatalog.getEnterpriseRequirement(principal.userId(), id));
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAuthority('REQUIREMENT_MANAGE')")
	public ApiResponse<EnterpriseRequirementResponse> updateRequirement(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long id,
			@Valid @RequestBody UpdateRequirementRequest request) {
		return ApiResponse.ok("Cập nhật yêu cầu dự án thành công",
				requirementCatalog.updateRequirement(principal.userId(), id, request));
	}

	@PatchMapping("/{id}/status")
	@PreAuthorize("hasAuthority('REQUIREMENT_MANAGE')")
	public ApiResponse<EnterpriseRequirementResponse> changeRequirementStatus(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long id,
			@Valid @RequestBody UpdateRequirementStatusRequest request) {
		return ApiResponse.ok("Cập nhật trạng thái yêu cầu dự án thành công",
				requirementCatalog.changeRequirementStatus(principal.userId(), id, request));
	}

	@DeleteMapping("/{id}")
	@PreAuthorize("hasAuthority('REQUIREMENT_MANAGE')")
	public ApiResponse<Void> deleteRequirement(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long id) {
		requirementCatalog.deleteRequirement(principal.userId(), id);
		return ApiResponse.ok("Xóa yêu cầu dự án thành công", null);
	}
}
