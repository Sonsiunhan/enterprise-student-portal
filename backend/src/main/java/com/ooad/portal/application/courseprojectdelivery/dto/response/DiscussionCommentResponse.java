package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.communication.Comment;
import java.time.Instant;

/**
 * Response DTO representing a discussion comment; masks content when
 * soft-deleted by a moderator (UC15).
 *
 * @author @Sonsiunhan
 */
public record DiscussionCommentResponse(Long id, Long channelId, long sequenceNumber, Long authorUserId,
		String authorName, String authorRole, String content, boolean deleted, Long moderatedByUserId,
		String moderatedByName, String moderationReason, Instant moderatedAt, Instant createdAt) {

	public static final String MODERATED_CONTENT_PLACEHOLDER = "[Bình luận đã bị ẩn bởi kiểm duyệt viên]";

	public static DiscussionCommentResponse from(Comment comment) {
		String visibleContent = comment.isDeleted() ? MODERATED_CONTENT_PLACEHOLDER : comment.getContent();
		Long moderatorId = comment.getModeratedBy() != null ? comment.getModeratedBy().getId() : null;
		String moderatorName = comment.getModeratedBy() != null ? comment.getModeratedBy().getFullName() : null;
		String authorRole = comment.getAuthor().getRole() != null ? comment.getAuthor().getRole().getCode() : null;
		return new DiscussionCommentResponse(comment.getId(), comment.getChannel().getId(), comment.getSequenceNumber(),
				comment.getAuthor().getId(), comment.getAuthor().getFullName(), authorRole, visibleContent,
				comment.isDeleted(), moderatorId, moderatorName, comment.getModerationReason(),
				comment.getModeratedAt(), comment.getCreatedAt());
	}
}
