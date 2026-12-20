package com.ooad.portal.services.notification.internal.email;

import com.ooad.portal.services.notification.NotificationEvent;

/**
 * Outbound email dispatch gateway invoked by
 * {@link com.ooad.portal.services.notification.internal.NotificationConsumer}.
 *
 * @author @Sonsiunhan
 */
public interface EmailGateway {

	void sendEmail(String recipientEmail, String subject, String body, NotificationEvent event);
}
