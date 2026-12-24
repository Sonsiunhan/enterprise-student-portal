package com.ooad.portal.services.notification.internal.email;

import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.internal.config.NotificationProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Production SMTP {@link EmailGateway} implementation backed by Spring's
 * {@link JavaMailSender}. Dispatches real outbound UTF-8 emails and classifies
 * delivery failures into permanent (immediate DLQ) vs. transient (exponential
 * backoff retry) exceptions.
 *
 * @author @Sonsiunhan
 */
@Component
@ConditionalOnProperty(prefix = "app.notification.email", name = "smtp-enabled", havingValue = "true")
@EnableConfigurationProperties(NotificationProperties.class)
public class SmtpEmailGateway implements EmailGateway {

	private static final Logger log = LoggerFactory.getLogger(SmtpEmailGateway.class);

	private final JavaMailSender mailSender;
	private final NotificationProperties properties;

	public SmtpEmailGateway(JavaMailSender mailSender, NotificationProperties properties) {
		this.mailSender = mailSender;
		this.properties = properties;
	}

	@Override
	public void sendEmail(String recipientEmail, String subject, String body, NotificationEvent event) {
		String eventId = event != null ? event.eventId() : "unknown";
		String normalizedRecipient = validateRecipientEmail(recipientEmail, eventId);

		try {
			MimeMessage mimeMessage = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, false, StandardCharsets.UTF_8.name());

			NotificationProperties.Email emailConfig = properties.email();
			helper.setFrom(emailConfig.from(), emailConfig.fromName());
			helper.setTo(normalizedRecipient);
			helper.setSubject(subject != null ? subject : "");
			String htmlBody = EmailTemplateRenderer.renderHtml(subject, body, event, emailConfig.fromName());
			helper.setText(htmlBody, true);

			mailSender.send(mimeMessage);
			log.info("[SmtpEmailGateway] Sent real email eventId={} type={} to={} subject={}", eventId,
					event != null ? event.eventType() : null, normalizedRecipient, subject);
		} catch (MailParseException | MailPreparationException | MessagingException | UnsupportedEncodingException ex) {
			throw EmailDeliveryException.permanentError(
					"Failed to construct email message for event " + eventId + ": " + ex.getMessage(), ex);
		} catch (MailException ex) {
			throw EmailDeliveryException.transientError(
					"SMTP delivery failed for event " + eventId + " to " + normalizedRecipient + ": " + ex.getMessage(),
					ex);
		}
	}

	private String validateRecipientEmail(String recipientEmail, String eventId) {
		if (recipientEmail == null || recipientEmail.isBlank()) {
			throw EmailDeliveryException.permanentError("Blank recipient email address for event " + eventId);
		}
		String trimmed = recipientEmail.trim();
		try {
			InternetAddress address = new InternetAddress(trimmed);
			address.validate();
			return trimmed;
		} catch (AddressException ex) {
			throw EmailDeliveryException
					.permanentError("Invalid recipient email address '" + trimmed + "' for event " + eventId, ex);
		}
	}
}
