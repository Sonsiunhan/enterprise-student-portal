package com.ooad.portal.application.notification.dto;

import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationEventType;
import com.ooad.portal.services.notification.NotificationRecord;
import com.ooad.portal.services.notification.NotificationStatus;
import java.time.Instant;

/**
 * Immutable API response DTO representing a user notification entry.
 *
 * @author @Sonsiunhan
 */
public record NotificationResponse(Long id, String eventId, NotificationEventType eventType,
		NotificationChannel channel, String title, String content, String referenceType, Long referenceId,
		NotificationStatus status, boolean read, Instant readAt, Instant sentAt, Instant createdAt) {

	public static NotificationResponse from(NotificationRecord record) {
		return new NotificationResponse(record.getId(), record.getEventId(), record.getEventType(), record.getChannel(),
				record.getTitle(), record.getContent(), record.getReferenceType(), record.getReferenceId(),
				record.getStatus(), record.isRead(), record.getReadAt(), record.getSentAt(), record.getCreatedAt());
	}
}
