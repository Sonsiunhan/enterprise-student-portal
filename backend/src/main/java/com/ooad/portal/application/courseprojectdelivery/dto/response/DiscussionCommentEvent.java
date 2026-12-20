package com.ooad.portal.application.courseprojectdelivery.dto.response;

import java.time.Instant;

/**
 * Immutable real-time discussion event published to Kafka topic
 * {@code discussion.comments} and broadcast over STOMP WebSocket
 * {@code /topic/channels/{channelId}} (UC15, P1-12).
 *
 * @author @Sonsiunhan
 */
public record DiscussionCommentEvent(String eventId, String eventType, Long channelId,
		DiscussionCommentResponse comment, Instant occurredAt) {

	public static final String EVENT_COMMENT_CREATED = "COMMENT_CREATED";
	public static final String EVENT_COMMENT_MODERATED = "COMMENT_MODERATED";
}
