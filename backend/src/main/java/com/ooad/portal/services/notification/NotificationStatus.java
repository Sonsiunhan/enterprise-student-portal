package com.ooad.portal.services.notification;

/**
 * Delivery lifecycle status for a persisted {@link NotificationRecord}.
 *
 * @author @Sonsiunhan
 */
public enum NotificationStatus {
	PENDING, SENT, RETRYING, DEAD_LETTER
}
