package com.ooad.portal.application.courseprojectdelivery;

import com.ooad.portal.application.courseprojectdelivery.dto.request.ModerateCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.OpenChannelRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.PostCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SubmitDeliverableRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateMilestoneProgressRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionChannelResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupMilestoneWorkspaceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneProgressResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.SubmissionResponse;
import com.ooad.portal.common.dto.PageResponse;
import java.util.List;
import org.springframework.data.domain.Pageable;

/**
 * Public subsystem interface for project execution workspace operations:
 * milestone progress tracking, versioned deliverable submissions, and 4-channel
 * real-time discussions with moderation ({@code [7]} {@code IProjectWorkspace},
 * UC15, UC17).
 *
 * @author @Sonsiunhan
 */
public interface IProjectWorkspace {

	List<GroupMilestoneWorkspaceResponse> getGroupMilestones(Long requesterUserId, String requesterRoleCode,
			Long groupId);

	MilestoneProgressResponse updateMilestoneProgress(Long studentUserId, Long milestoneId,
			UpdateMilestoneProgressRequest request);

	SubmissionResponse submitDeliverable(Long studentUserId, Long milestoneId, SubmitDeliverableRequest request,
			String headerIdempotencyKey);

	/**
	 * Opens or retrieves a role-scoped discussion channel for one of the 4 UC15
	 * channel types.
	 *
	 * @author @Sonsiunhan
	 */
	DiscussionChannelResponse openOrGetChannel(Long requesterUserId, String requesterRoleCode,
			OpenChannelRequest request);

	/**
	 * Retrieves ordered comments for a discussion channel, supporting
	 * {@code afterSequence} replay on WebSocket reconnect (UC15, P1-12).
	 *
	 * @author @Sonsiunhan
	 */
	PageResponse<DiscussionCommentResponse> getChannelComments(Long requesterUserId, String requesterRoleCode,
			Long channelId, Long afterSequence, Pageable pageable);

	/**
	 * Persists a new comment with monotonic per-channel sequence number and
	 * publishes an event to Kafka after commit (UC15, P1-12).
	 *
	 * @author @Sonsiunhan
	 */
	DiscussionCommentResponse postComment(Long authorUserId, String authorRoleCode, Long channelId,
			PostCommentRequest request);

	/**
	 * Soft-deletes a violating comment during moderation and publishes a moderation
	 * event (UC15).
	 *
	 * @author @Sonsiunhan
	 */
	DiscussionCommentResponse moderateComment(Long moderatorUserId, String moderatorRoleCode, Long commentId,
			ModerateCommentRequest request);
}
