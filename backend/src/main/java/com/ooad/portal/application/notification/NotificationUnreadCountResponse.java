package com.ooad.portal.application.notification;

/**
 * Immutable response payload carrying the unread notification count for the
 * authenticated user.
 *
 * @author @Sonsiunhan
 */
public record NotificationUnreadCountResponse(long unreadCount) {
}
