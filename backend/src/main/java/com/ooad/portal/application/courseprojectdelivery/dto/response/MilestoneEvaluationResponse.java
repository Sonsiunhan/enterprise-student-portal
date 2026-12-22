package com.ooad.portal.application.courseprojectdelivery.dto.response;

import java.util.List;

public record MilestoneEvaluationResponse(AssignmentMilestoneResponse milestone, List<GradeResponse> academicResults,
		List<AcceptanceResponse> acceptanceResults) {
}
