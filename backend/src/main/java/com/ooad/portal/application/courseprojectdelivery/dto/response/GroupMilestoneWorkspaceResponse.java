package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.projectexecution.MilestoneProgress;
import com.ooad.portal.domain.projectexecution.ProgressStatus;
import com.ooad.portal.domain.projectexecution.Submission;
import java.time.Instant;
import java.util.List;

/**
 * Response DTO combining a class milestone, the group's progress, remaining
 * submission quota, and versioned submission history (UC17).
 *
 * @author @Sonsiunhan
 */
public record GroupMilestoneWorkspaceResponse(Long milestoneId, Long sourceMilestoneId, String title,
		String deliverableDescription, int orderIndex, Instant dueAt, int maxSubmissions, int submissionCount,
		int remainingSubmissions, boolean overdue, int progressPercent, ProgressStatus progressStatus,
		String progressNote, List<SubmissionResponse> submissions) {

	public static GroupMilestoneWorkspaceResponse from(AssignmentMilestone milestone, MilestoneProgress progress,
			List<Submission> submissions, Instant now) {
		Long sourceId = milestone.getSourceMilestone() != null ? milestone.getSourceMilestone().getId() : null;
		int count = submissions.size();
		int remaining = Math.max(0, milestone.getMaxSubmissions() - count);
		boolean overdue = now.isAfter(milestone.getDueAt());

		int percent = progress != null ? progress.getProgressPercent() : 0;
		ProgressStatus status;
		if (count > 0 || (progress != null && progress.getStatus() == ProgressStatus.SUBMITTED)) {
			status = ProgressStatus.SUBMITTED;
		} else if (overdue) {
			status = ProgressStatus.OVERDUE;
		} else {
			status = progress != null ? progress.getStatus() : ProgressStatus.IN_PROGRESS;
		}
		String note = progress != null ? progress.getNote() : null;
		List<SubmissionResponse> submissionResponses = submissions.stream().map(SubmissionResponse::from).toList();

		return new GroupMilestoneWorkspaceResponse(milestone.getId(), sourceId, milestone.getTitle(),
				milestone.getDeliverableDescription(), milestone.getOrderIndex(), milestone.getDueAt(),
				milestone.getMaxSubmissions(), count, remaining, overdue, percent, status, note, submissionResponses);
	}
}
