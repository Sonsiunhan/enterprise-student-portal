package com.ooad.portal.application.requirementcatalog.dto.response;

import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import java.time.Instant;

/**
 * Immutable API summary item returned when lecturers search published
 * enterprise requirements (UC11).
 *
 * @author Hieu
 */
public record PublicRequirementSummaryResponse(Long id, Long enterpriseId, String companyName, String title,
		String objective, String domainTag, String techStack, RequirementStatus status, Instant registrationDeadline,
		Instant overallDeadline, boolean registrationOpen, boolean receivedByCurrentLecturer, Instant createdAt) {

	public static PublicRequirementSummaryResponse from(Requirement requirement, Instant now,
			boolean receivedByCurrentLecturer) {
		Enterprise enterprise = requirement.getEnterprise();
		boolean regOpen = requirement.getStatus() == RequirementStatus.PUBLISHED
				&& (requirement.getRegistrationDeadline() == null
						|| !requirement.getRegistrationDeadline().isBefore(now));
		return new PublicRequirementSummaryResponse(requirement.getId(),
				enterprise != null ? enterprise.getUserId() : null,
				enterprise != null ? enterprise.getCompanyName() : null, requirement.getTitle(),
				requirement.getObjective(), requirement.getDomainTag(), requirement.getTechStack(),
				requirement.getStatus(), requirement.getRegistrationDeadline(), requirement.getOverallDeadline(),
				regOpen, receivedByCurrentLecturer, requirement.getCreatedAt());
	}
}
