package com.ooad.portal.services.notification.internal.email;

import com.ooad.portal.services.notification.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default structured-logging {@link EmailGateway} implementation for
 * development, demo, and CI environments.
 *
 * @author @Sonsiunhan
 */
@Component
public class LoggingEmailGateway implements EmailGateway {

	private static final Logger log = LoggerFactory.getLogger(LoggingEmailGateway.class);

	@Override
	public void sendEmail(String recipientEmail, String subject, String body, NotificationEvent event) {
		if (recipientEmail == null || recipientEmail.isBlank() || !recipientEmail.contains("@")) {
			throw EmailDeliveryException.permanentError("Invalid recipient email address for event " + event.eventId());
		}
		log.info("[EmailGateway] Dispatched email eventId={} type={} to={} subject={}", event.eventId(),
				event.eventType(), recipientEmail, subject);
	}
}
