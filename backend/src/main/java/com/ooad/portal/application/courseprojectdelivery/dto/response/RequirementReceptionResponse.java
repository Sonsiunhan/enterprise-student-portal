package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import java.time.Instant;

/**
 * Immutable API response representing a lecturer's adoption record for an
 * enterprise requirement (UC12).
 *
 * @author Hieu
 */
public record RequirementReceptionResponse(Long receptionId, Long requirementId, String requirementTitle,
		String domainTag, RequirementStatus requirementStatus, Long enterpriseId, String companyName, Long lecturerId,
		Instant receivedAt, String notes, boolean assignedToClass) {

	public static RequirementReceptionResponse from(RequirementReception reception, boolean assignedToClass) {
		Requirement requirement = reception.getRequirement();
		Enterprise enterprise = requirement != null ? requirement.getEnterprise() : null;
		return new RequirementReceptionResponse(reception.getId(), requirement != null ? requirement.getId() : null,
				requirement != null ? requirement.getTitle() : null,
				requirement != null ? requirement.getDomainTag() : null,
				requirement != null ? requirement.getStatus() : null,
				enterprise != null ? enterprise.getUserId() : null,
				enterprise != null ? enterprise.getCompanyName() : null,
				reception.getLecturer() != null ? reception.getLecturer().getUserId() : null, reception.getReceivedAt(),
				reception.getNotes(), assignedToClass);
	}
}
