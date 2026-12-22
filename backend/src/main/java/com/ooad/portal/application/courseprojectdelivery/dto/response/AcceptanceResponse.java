package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.evaluation.AcceptanceStatus;
import com.ooad.portal.domain.evaluation.EnterpriseAcceptance;
import java.time.Instant;

public record AcceptanceResponse(Long id, Long submissionId, int versionNumber, AcceptanceStatus status,
		String feedback, Instant evaluatedAt) {
	public static AcceptanceResponse from(EnterpriseAcceptance acceptance) {
		var submission = acceptance.getSubmission();
		return new AcceptanceResponse(acceptance.getId(), submission.getId(), submission.getVersionNumber(),
				acceptance.getStatus(), acceptance.getFeedback(), acceptance.getEvaluatedAt());
	}
}
