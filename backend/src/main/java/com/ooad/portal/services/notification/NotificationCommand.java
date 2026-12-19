package com.ooad.portal.services.notification;

/**
 * Immutable input command submitted by business modules to
 * {@link INotificationService}.
 *
 * @author @Sonsiunhan
 */
public record NotificationCommand(Long recipientUserId, String recipientEmail, NotificationEventType eventType,
		NotificationChannel channel, String title, String content, String referenceType, Long referenceId) {
}
