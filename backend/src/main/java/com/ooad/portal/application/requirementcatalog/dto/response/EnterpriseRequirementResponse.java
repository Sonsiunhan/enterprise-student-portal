package com.ooad.portal.application.requirementcatalog.dto.response;

import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import java.time.Instant;
import java.util.List;

/**
 * Immutable API response representing an enterprise project requirement, its
 * ordered template milestones, and reception metadata (UC09).
 *
 * @author Hieu
 */
public record EnterpriseRequirementResponse(Long id, Long enterpriseId, String companyName, String title,
		String objective, String description, String domainTag, String techStack, RequirementStatus status,
		Instant registrationDeadline, Instant overallDeadline, boolean hasReceptions, long receptionCount,
		List<EnterpriseMilestoneResponse> milestones, Instant createdAt, Instant updatedAt) {

	public static EnterpriseRequirementResponse from(Requirement requirement, List<Milestone> milestones,
			long receptionCount) {
		Enterprise enterprise = requirement.getEnterprise();
		List<EnterpriseMilestoneResponse> milestoneItems = milestones.stream().map(EnterpriseMilestoneResponse::from)
				.toList();
		return new EnterpriseRequirementResponse(requirement.getId(),
				enterprise != null ? enterprise.getUserId() : null,
				enterprise != null ? enterprise.getCompanyName() : null, requirement.getTitle(),
				requirement.getObjective(), requirement.getDescription(), requirement.getDomainTag(),
				requirement.getTechStack(), requirement.getStatus(), requirement.getRegistrationDeadline(),
				requirement.getOverallDeadline(), receptionCount > 0, receptionCount, milestoneItems,
				requirement.getCreatedAt(), requirement.getUpdatedAt());
	}
}
