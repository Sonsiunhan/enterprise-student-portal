package com.ooad.portal.application.requirementcatalog;

import com.ooad.portal.application.requirementcatalog.dto.response.PublicRequirementDetailResponse;
import com.ooad.portal.application.requirementcatalog.dto.response.PublicRequirementSummaryResponse;
import com.ooad.portal.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Public subsystem interface for searching and inspecting published enterprise
 * requirements ({@code [7]} {@code IRequirementQuery}, UC11).
 *
 * @author Hieu
 */
public interface IRequirementQuery {

	PageResponse<PublicRequirementSummaryResponse> searchPublishedRequirements(String keyword, String domainTag,
			Long enterpriseId, String enterpriseName, boolean openOnly, Long currentUserId, Pageable pageable);

	PublicRequirementDetailResponse getRequirementDetails(Long requirementId, Long currentUserId);
}
