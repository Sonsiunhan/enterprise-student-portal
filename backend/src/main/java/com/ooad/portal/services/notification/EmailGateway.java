package com.ooad.portal.services.notification;

/**
 * Outbound email dispatch gateway invoked by {@link NotificationConsumer}.
 *
 * @author @Sonsiunhan
 */
public interface EmailGateway {

	void sendEmail(String recipientEmail, String subject, String body, NotificationEvent event);
}
