package com.ooad.portal.application.requirementcatalog;

import com.ooad.portal.application.requirementcatalog.dto.CreateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.EnterpriseRequirementResponse;
import com.ooad.portal.application.requirementcatalog.dto.UpdateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.UpdateRequirementStatusRequest;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import org.springframework.data.domain.Pageable;

/**
 * Public subsystem interface for enterprise project requirement and template
 * milestone management ({@code [7]} {@code IRequirementCatalog}, UC09).
 *
 * @author Hieu
 */
public interface IRequirementCatalog {

	EnterpriseRequirementResponse createRequirement(Long enterpriseUserId, CreateRequirementRequest request);

	PageResponse<EnterpriseRequirementResponse> listEnterpriseRequirements(Long enterpriseUserId,
			RequirementStatus status, String keyword, Pageable pageable);

	EnterpriseRequirementResponse getEnterpriseRequirement(Long enterpriseUserId, Long requirementId);

	EnterpriseRequirementResponse updateRequirement(Long enterpriseUserId, Long requirementId,
			UpdateRequirementRequest request);

	EnterpriseRequirementResponse changeRequirementStatus(Long enterpriseUserId, Long requirementId,
			UpdateRequirementStatusRequest request);

	void deleteRequirement(Long enterpriseUserId, Long requirementId);
}
