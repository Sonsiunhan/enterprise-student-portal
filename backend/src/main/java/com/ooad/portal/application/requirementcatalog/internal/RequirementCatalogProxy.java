package com.ooad.portal.application.requirementcatalog.internal;

import com.ooad.portal.application.requirementcatalog.IRequirementCatalog;
import com.ooad.portal.application.requirementcatalog.IRequirementQuery;
import com.ooad.portal.application.requirementcatalog.dto.request.CreateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.UpdateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.UpdateRequirementStatusRequest;
import com.ooad.portal.application.requirementcatalog.dto.response.EnterpriseRequirementResponse;
import com.ooad.portal.application.requirementcatalog.dto.response.PublicRequirementDetailResponse;
import com.ooad.portal.application.requirementcatalog.dto.response.PublicRequirementSummaryResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Thin package-private Subsystem Proxy (Facade + Delegation) implementing
 * {@link IRequirementCatalog} and {@link IRequirementQuery} for
 * {@code Application.RequirementCatalog} ([7] §2.2, UC09, UC11).
 *
 * @author Hieu
 */
@Service
class RequirementCatalogProxy implements IRequirementCatalog, IRequirementQuery {

	private final EnterpriseRequirementService enterpriseRequirementService;
	private final RequirementQueryService requirementQueryService;

	RequirementCatalogProxy(EnterpriseRequirementService enterpriseRequirementService,
			RequirementQueryService requirementQueryService) {
		this.enterpriseRequirementService = enterpriseRequirementService;
		this.requirementQueryService = requirementQueryService;
	}

	@Override
	public EnterpriseRequirementResponse createRequirement(Long enterpriseUserId, CreateRequirementRequest request) {
		return enterpriseRequirementService.createRequirement(enterpriseUserId, request);
	}

	@Override
	public PageResponse<EnterpriseRequirementResponse> listEnterpriseRequirements(Long enterpriseUserId,
			RequirementStatus status, String keyword, Pageable pageable) {
		return enterpriseRequirementService.listEnterpriseRequirements(enterpriseUserId, status, keyword, pageable);
	}

	@Override
	public EnterpriseRequirementResponse getEnterpriseRequirement(Long enterpriseUserId, Long requirementId) {
		return enterpriseRequirementService.getEnterpriseRequirement(enterpriseUserId, requirementId);
	}

	@Override
	public EnterpriseRequirementResponse updateRequirement(Long enterpriseUserId, Long requirementId,
			UpdateRequirementRequest request) {
		return enterpriseRequirementService.updateRequirement(enterpriseUserId, requirementId, request);
	}

	@Override
	public EnterpriseRequirementResponse changeRequirementStatus(Long enterpriseUserId, Long requirementId,
			UpdateRequirementStatusRequest request) {
		return enterpriseRequirementService.changeRequirementStatus(enterpriseUserId, requirementId, request);
	}

	@Override
	public void deleteRequirement(Long enterpriseUserId, Long requirementId) {
		enterpriseRequirementService.deleteRequirement(enterpriseUserId, requirementId);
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
