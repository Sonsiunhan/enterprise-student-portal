package com.ooad.portal.application.requirementcatalog.internal;

import com.ooad.portal.application.requirementcatalog.IRequirementCatalog;
import com.ooad.portal.application.requirementcatalog.dto.CreateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.EnterpriseRequirementResponse;
import com.ooad.portal.application.requirementcatalog.dto.UpdateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.UpdateRequirementStatusRequest;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Thin package-private Subsystem Proxy (Facade + Delegation) implementing
 * {@link IRequirementCatalog} for {@code Application.RequirementCatalog} ([7]
 * §2.2, UC09).
 *
 * @author Hieu
 */
@Service
class RequirementCatalogProxy implements IRequirementCatalog {

	private final EnterpriseRequirementService enterpriseRequirementService;

	RequirementCatalogProxy(EnterpriseRequirementService enterpriseRequirementService) {
		this.enterpriseRequirementService = enterpriseRequirementService;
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
}
