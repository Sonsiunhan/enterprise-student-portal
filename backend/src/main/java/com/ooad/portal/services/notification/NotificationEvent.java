package com.ooad.portal.services.notification;

import java.time.Instant;

/**
 * Immutable Kafka event payload published to {@code notification.events} and
 * {@code notification.dlq}.
 *
 * @author @Sonsiunhan
 */
public record NotificationEvent(String eventId, Long recipientUserId, String recipientEmail,
		NotificationEventType eventType, NotificationChannel channel, String title, String content,
		String referenceType, Long referenceId, int attemptCount, Instant occurredAt) {

	/**
	 * Returns a new copy of this event with an updated delivery attempt counter.
	 *
	 * @author @Sonsiunhan
	 */
	public NotificationEvent withAttemptCount(int nextAttemptCount) {
		return new NotificationEvent(eventId, recipientUserId, recipientEmail, eventType, channel, title, content,
				referenceType, referenceId, nextAttemptCount, occurredAt);
	}
}
