package com.ooad.portal.application.requirementcatalog.web;

import com.ooad.portal.application.requirementcatalog.IRequirementQuery;
import com.ooad.portal.application.requirementcatalog.dto.response.PublicRequirementDetailResponse;
import com.ooad.portal.application.requirementcatalog.dto.response.PublicRequirementSummaryResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling lecturer search and inspection of published
 * enterprise requirements ({@code [7]} {@code RequirementSearchEngine}, UC11).
 *
 * @author Hieu
 */
@RestController
@RequestMapping("/api/v1/requirements")
public class RequirementSearchEngine {

	private static final int MAX_PAGE_SIZE = 100;

	private final IRequirementQuery requirementQuery;

	public RequirementSearchEngine(IRequirementQuery requirementQuery) {
		this.requirementQuery = requirementQuery;
	}

	@GetMapping
	@PreAuthorize("hasAuthority('REQUIREMENT_SEARCH')")
	public ApiResponse<PageResponse<PublicRequirementSummaryResponse>> searchPublishedRequirements(
			@AuthenticationPrincipal PortalUserPrincipal principal, @RequestParam(required = false) String keyword,
			@RequestParam(required = false) String domainTag, @RequestParam(required = false) Long enterpriseId,
			@RequestParam(required = false) String enterpriseName,
			@RequestParam(defaultValue = "false") boolean openOnly, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
		Long callerId = principal != null ? principal.userId() : null;
		return ApiResponse.ok("Tìm kiếm danh sách yêu cầu dự án thành công",
				requirementQuery.searchPublishedRequirements(keyword, domainTag, enterpriseId, enterpriseName, openOnly,
						callerId, PageRequest.of(safePage, safeSize)));
	}

	@GetMapping("/{id:\\d+}")
	@PreAuthorize("hasAuthority('REQUIREMENT_SEARCH')")
	public ApiResponse<PublicRequirementDetailResponse> getRequirementDetail(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long id) {
		Long callerId = principal != null ? principal.userId() : null;
		return ApiResponse.ok("Lấy chi tiết yêu cầu dự án thành công",
				requirementQuery.getRequirementDetails(id, callerId));
	}
}
