package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import java.time.Instant;
import java.util.List;

/**
 * Response DTO representing a lecturer's class project assignment and its
 * cloned {@link AssignmentMilestone} schedule (UC13).
 *
 * @author @Sonsiunhan
 */
public record AssignmentResponse(Long id, Long courseClassId, String classCode, String courseName, String semester,
		Long receptionId, Long requirementId, String requirementTitle, String enterpriseName, String title,
		String instructions, int minGroupSize, int maxGroupSize, int maxSubmissionsPerMilestone, boolean groupLocked,
		AssignmentStatus status, boolean hasSubmissions, List<AssignmentMilestoneResponse> milestones,
		Instant createdAt, Instant updatedAt) {

	public static AssignmentResponse from(Assignment assignment, List<AssignmentMilestone> milestones,
			boolean hasSubmissions) {
		CourseClass courseClass = assignment.getCourseClass();
		Requirement requirement = assignment.getReception().getRequirement();
		String enterpriseName = requirement.getEnterprise() != null
				? requirement.getEnterprise().getCompanyName()
				: null;
		List<AssignmentMilestoneResponse> milestoneResponses = milestones.stream()
				.map(AssignmentMilestoneResponse::from).toList();
		return new AssignmentResponse(assignment.getId(), courseClass.getId(), courseClass.getClassCode(),
				courseClass.getCourseName(), courseClass.getSemester(), assignment.getReception().getId(),
				requirement.getId(), requirement.getTitle(), enterpriseName, assignment.getTitle(),
				assignment.getInstructions(), assignment.getMinGroupSize(), assignment.getMaxGroupSize(),
				assignment.getMaxSubmissionsPerMilestone(), assignment.isGroupLocked(), assignment.getStatus(),
				hasSubmissions, milestoneResponses, assignment.getCreatedAt(), assignment.getUpdatedAt());
	}
}
