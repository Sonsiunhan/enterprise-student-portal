package com.ooad.portal.application.courseprojectdelivery;

import com.ooad.portal.application.courseprojectdelivery.dto.request.SubmitDeliverableRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateMilestoneProgressRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupMilestoneWorkspaceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneProgressResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.SubmissionResponse;
import java.util.List;

/**
 * Public subsystem interface for project execution workspace operations:
 * milestone progress tracking and versioned deliverable submissions
 * ({@code [7]} {@code IProjectWorkspace}, UC17).
 *
 * @author @Sonsiunhan
 */
public interface IProjectWorkspace {

	/**
	 * Lists all assignment milestones for a student group along with completion
	 * progress, remaining submission quota, and versioned submission history
	 * (UC17).
	 *
	 * @author @Sonsiunhan
	 */
	List<GroupMilestoneWorkspaceResponse> getGroupMilestones(Long requesterUserId, String requesterRoleCode,
			Long groupId);

	/**
	 * Updates a group's completion percentage and note on an assignment milestone
	 * (UC17).
	 *
	 * @author @Sonsiunhan
	 */
	MilestoneProgressResponse updateMilestoneProgress(Long studentUserId, Long milestoneId,
			UpdateMilestoneProgressRequest request);

	/**
	 * Submits a versioned deliverable file for a milestone as the group leader with
	 * deadline, quota, file ownership, and idempotency enforcement, emitting Kafka
	 * notifications (UC17).
	 *
	 * @author @Sonsiunhan
	 */
	SubmissionResponse submitDeliverable(Long studentUserId, Long milestoneId, SubmitDeliverableRequest request,
			String headerIdempotencyKey);
}
