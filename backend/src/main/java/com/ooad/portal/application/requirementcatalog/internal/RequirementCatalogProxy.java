package com.ooad.portal.application.requirementcatalog.internal;

import com.ooad.portal.application.requirementcatalog.IRequirementQuery;
import com.ooad.portal.application.requirementcatalog.dto.PublicRequirementDetailResponse;
import com.ooad.portal.application.requirementcatalog.dto.PublicRequirementSummaryResponse;
import com.ooad.portal.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Thin package-private Subsystem Proxy (Facade + Delegation) implementing
 * {@link IRequirementQuery} for {@code Application.RequirementCatalog} ([7]
 * §2.2, UC11).
 *
 * @author Hieu
 */
@Service
class RequirementCatalogProxy implements IRequirementQuery {

	private final RequirementQueryService requirementQueryService;

	RequirementCatalogProxy(RequirementQueryService requirementQueryService) {
		this.requirementQueryService = requirementQueryService;
	}

	@Override
	public PageResponse<PublicRequirementSummaryResponse> searchPublishedRequirements(String keyword, String domainTag,
			Long enterpriseId, String enterpriseName, boolean openOnly, Long currentUserId, Pageable pageable) {
		return requirementQueryService.searchPublishedRequirements(keyword, domainTag, enterpriseId, enterpriseName,
				openOnly, currentUserId, pageable);
	}

	@Override
	public PublicRequirementDetailResponse getRequirementDetails(Long requirementId, Long currentUserId) {
		return requirementQueryService.getRequirementDetails(requirementId, currentUserId);
	}
}
