package com.ooad.portal.application.requirementcatalog.dto.response;

import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import java.time.Instant;
import java.util.List;

/**
 * Immutable API detail response returned when viewing a published requirement
 * along with its ordered template milestones (UC11).
 *
 * @author Hieu
 */
public record PublicRequirementDetailResponse(Long id, Long enterpriseId, String companyName, String companyWebsite,
		String companyDescription, String title, String objective, String description, String domainTag,
		String techStack, RequirementStatus status, Instant registrationDeadline, Instant overallDeadline,
		boolean registrationOpen, boolean receivedByCurrentLecturer, List<PublicMilestoneResponse> milestones,
		Instant createdAt, Instant updatedAt) {

	public static PublicRequirementDetailResponse from(Requirement requirement, List<Milestone> milestones, Instant now,
			boolean receivedByCurrentLecturer) {
		Enterprise enterprise = requirement.getEnterprise();
		boolean regOpen = requirement.getStatus() == RequirementStatus.PUBLISHED
				&& (requirement.getRegistrationDeadline() == null
						|| !requirement.getRegistrationDeadline().isBefore(now));
		List<PublicMilestoneResponse> milestoneItems = milestones.stream().map(PublicMilestoneResponse::from).toList();
		return new PublicRequirementDetailResponse(requirement.getId(),
				enterprise != null ? enterprise.getUserId() : null,
				enterprise != null ? enterprise.getCompanyName() : null,
				enterprise != null ? enterprise.getWebsite() : null,
				enterprise != null ? enterprise.getDescription() : null, requirement.getTitle(),
				requirement.getObjective(), requirement.getDescription(), requirement.getDomainTag(),
				requirement.getTechStack(), requirement.getStatus(), requirement.getRegistrationDeadline(),
				requirement.getOverallDeadline(), regOpen, receivedByCurrentLecturer, milestoneItems,
				requirement.getCreatedAt(), requirement.getUpdatedAt());
	}
}
