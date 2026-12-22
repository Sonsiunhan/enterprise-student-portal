package com.ooad.portal.application.courseprojectdelivery.dto.response;

import java.util.List;

public record LecturerGroupResponse(Long groupId, String groupName, MilestoneProgressResponse progress,
		List<ReviewedSubmission> submissions) {
	public record ReviewedSubmission(SubmissionResponse submission, GradeResponse grade) {
	}
}
