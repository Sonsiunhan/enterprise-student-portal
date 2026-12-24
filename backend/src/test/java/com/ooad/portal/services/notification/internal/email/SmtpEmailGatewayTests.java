package com.ooad.portal.services.notification.internal.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.NotificationEventType;
import com.ooad.portal.services.notification.internal.config.NotificationProperties;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.time.Instant;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Unit tests for {@link SmtpEmailGateway} verifying UTF-8 MIME message
 * construction, recipient validation, and transient vs. permanent SMTP error
 * classification.
 *
 * @author @Sonsiunhan
 */
class SmtpEmailGatewayTests {

	private JavaMailSender mailSender;
	private SmtpEmailGateway gateway;

	@BeforeEach
	void setUp() {
		mailSender = mock(JavaMailSender.class);
		when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
		NotificationProperties properties = new NotificationProperties(
				new NotificationProperties.Kafka(true, "notification.events", "notification.dlq"),
				new NotificationProperties.Retry(true, 3, 2000L, 2.0d, 30000L),
				new NotificationProperties.Email(true, "portal.sender@gmail.com", "Enterprise Student Portal"));
		gateway = new SmtpEmailGateway(mailSender, properties);
	}

	@Test
	void sendEmailBuildsUtf8MimeMessageAndDispatchesViaJavaMailSender() throws Exception {
		NotificationEvent event = sampleEvent("evt-smtp-1", "recipient@example.com");

		gateway.sendEmail("recipient@example.com", "Thông báo duyệt đề tài",
				"Xin chào, đề tài của nhóm đã được giảng viên phê duyệt.", event);

		ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
		verify(mailSender).send(captor.capture());

		MimeMessage sent = captor.getValue();
		assertThat(sent.getAllRecipients()[0].toString()).isEqualTo("recipient@example.com");
		assertThat(sent.getFrom()[0].toString()).contains("portal.sender@gmail.com");
		assertThat(sent.getSubject()).isEqualTo("Thông báo duyệt đề tài");
		assertThat(sent.getContent().toString()).contains("phê duyệt");
	}

	@Test
	void invalidRecipientThrowsPermanentErrorWithoutCallingMailSender() {
		NotificationEvent event = sampleEvent("evt-smtp-bad", "not-an-email");

		assertThatThrownBy(() -> gateway.sendEmail("not-an-email", "Subject", "Body", event))
				.isInstanceOf(EmailDeliveryException.class)
				.satisfies(ex -> assertThat(((EmailDeliveryException) ex).isTransientFailure()).isFalse());

		verify(mailSender, never()).send(any(MimeMessage.class));
	}

	@Test
	void smtpSendFailureThrowsTransientErrorForRetryBackoff() {
		NotificationEvent event = sampleEvent("evt-smtp-net", "student@example.com");
		doThrow(new MailSendException("Connection timed out")).when(mailSender).send(any(MimeMessage.class));

		assertThatThrownBy(() -> gateway.sendEmail("student@example.com", "Subject", "Body", event))
				.isInstanceOf(EmailDeliveryException.class)
				.satisfies(ex -> assertThat(((EmailDeliveryException) ex).isTransientFailure()).isTrue());
	}

	@Test
	void mailParseFailureThrowsPermanentError() {
		NotificationEvent event = sampleEvent("evt-smtp-parse", "student@example.com");
		doThrow(new MailParseException("Malformed header")).when(mailSender).send(any(MimeMessage.class));

		assertThatThrownBy(() -> gateway.sendEmail("student@example.com", "Subject", "Body", event))
				.isInstanceOf(EmailDeliveryException.class)
				.satisfies(ex -> assertThat(((EmailDeliveryException) ex).isTransientFailure()).isFalse());
	}

	private NotificationEvent sampleEvent(String eventId, String recipientEmail) {
		return new NotificationEvent(eventId, 10L, recipientEmail, NotificationEventType.REQUIREMENT_SUBMITTED,
				NotificationChannel.EMAIL, "Subject", "Body", "REQUIREMENT", 99L, 0, Instant.now());
	}
}
