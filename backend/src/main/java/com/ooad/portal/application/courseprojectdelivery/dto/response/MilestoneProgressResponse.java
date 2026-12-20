package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.projectexecution.MilestoneProgress;
import com.ooad.portal.domain.projectexecution.ProgressStatus;
import java.time.Instant;

/**
 * Response DTO describing a group's progress update on an assignment milestone
 * (UC17).
 *
 * @author @Sonsiunhan
 */
public record MilestoneProgressResponse(Long id, Long groupId, Long assignmentMilestoneId, int progressPercent,
		ProgressStatus status, String note, Long updatedByUserId, String updatedByName, Instant updatedAt) {

	public static MilestoneProgressResponse from(MilestoneProgress progress) {
		Long updaterId = progress.getUpdatedBy() != null ? progress.getUpdatedBy().getUserId() : null;
		String updaterName = progress.getUpdatedBy() != null ? progress.getUpdatedBy().getUser().getFullName() : null;
		return new MilestoneProgressResponse(progress.getId(), progress.getGroup().getId(),
				progress.getAssignmentMilestone().getId(), progress.getProgressPercent(), progress.getStatus(),
				progress.getNote(), updaterId, updaterName, progress.getUpdatedAt());
	}
}
