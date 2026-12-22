package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.evaluation.AcademicEvaluation;
import java.math.BigDecimal;
import java.time.Instant;

public record GradeResponse(Long id, Long submissionId, int versionNumber, BigDecimal score, String comment,
		boolean published, Instant publishedAt) {
	public static GradeResponse from(AcademicEvaluation evaluation) {
		var submission = evaluation.getSubmission();
		return new GradeResponse(evaluation.getId(), submission.getId(), submission.getVersionNumber(),
				evaluation.getScore(), evaluation.getComment(), evaluation.isPublished(), evaluation.getPublishedAt());
	}
}
