package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.services.filestorage.FileMetadata;
import java.time.Instant;

/**
 * Response DTO describing a versioned group submission attached to a milestone
 * (UC17).
 *
 * @author @Sonsiunhan
 */
public record SubmissionResponse(Long id, Long groupId, Long assignmentMilestoneId, int versionNumber, Long fileId,
		String originalFilename, String contentType, long sizeBytes, String sha256Hash, Long submittedByUserId,
		String submittedByName, String note, String idempotencyKey, Instant submittedAt) {

	public static SubmissionResponse from(Submission submission) {
		FileMetadata file = submission.getFile();
		return new SubmissionResponse(submission.getId(), submission.getGroup().getId(),
				submission.getAssignmentMilestone().getId(), submission.getVersionNumber(), file.getId(),
				file.getOriginalFilename(), file.getContentType(), file.getSizeBytes(), file.getSha256Hash(),
				submission.getSubmittedBy().getUserId(), submission.getSubmittedBy().getUser().getFullName(),
				submission.getNote(), submission.getIdempotencyKey(), submission.getSubmittedAt());
	}
}
