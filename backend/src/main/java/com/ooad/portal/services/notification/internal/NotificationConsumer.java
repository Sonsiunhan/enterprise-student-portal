package com.ooad.portal.services.notification.internal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.NotificationRecord;
import com.ooad.portal.services.notification.NotificationStatus;
import com.ooad.portal.services.notification.internal.config.NotificationProperties;
import com.ooad.portal.services.notification.internal.email.EmailDeliveryException;
import com.ooad.portal.services.notification.internal.email.EmailGateway;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asynchronous notification worker consuming events from
 * {@code notification.events}, dispatching outbound emails via
 * {@link EmailGateway}, applying bounded exponential backoff on transient
 * failures, and routing unrecoverable events to {@code notification.dlq}.
 *
 * @author @Sonsiunhan
 */
@Component
public class NotificationConsumer {

	private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

	private final NotificationRecordRepository notificationRecordRepository;
	private final EmailGateway emailGateway;
	private final NotificationProducer notificationProducer;
	private final NotificationProperties properties;
	private final ObjectMapper objectMapper;

	public NotificationConsumer(NotificationRecordRepository notificationRecordRepository, EmailGateway emailGateway,
			NotificationProducer notificationProducer, NotificationProperties properties, ObjectMapper objectMapper) {
		this.notificationRecordRepository = notificationRecordRepository;
		this.emailGateway = emailGateway;
		this.notificationProducer = notificationProducer;
		this.properties = properties;
		this.objectMapper = objectMapper;
	}

	/**
	 * Kafka listener entry point active when Kafka notification consumption is
	 * enabled.
	 *
	 * @author @Sonsiunhan
	 */
	@KafkaListener(topics = "${app.notification.kafka.topic:notification.events}", groupId = "${app.notification.kafka.group-id:portal-notification-worker}", autoStartup = "${app.notification.kafka.consumer-enabled:${app.notification.kafka.enabled:true}}")
	public void onKafkaMessage(String payload) {
		try {
			NotificationEvent event = objectMapper.readValue(payload, NotificationEvent.class);
			handleEvent(event);
		} catch (JsonProcessingException ex) {
			log.error("Discarding malformed notification JSON payload: {}", payload, ex);
		}
	}

	/**
	 * Processes a single notification event idempotently with bounded retry backoff
	 * and DLQ routing.
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	public void handleEvent(NotificationEvent event) {
		if (event == null || event.eventId() == null) {
			return;
		}
		Optional<NotificationRecord> recordOpt = notificationRecordRepository.findByEventId(event.eventId());
		if (recordOpt.isEmpty()) {
			log.warn("Notification record not found for eventId={}, skipping", event.eventId());
			return;
		}

		NotificationRecord record = recordOpt.get();
		if (record.getStatus() == NotificationStatus.SENT || record.getStatus() == NotificationStatus.DEAD_LETTER) {
			return;
		}

		try {
			if (record.getChannel() == NotificationChannel.EMAIL || record.getChannel() == NotificationChannel.BOTH) {
				emailGateway.sendEmail(record.getRecipientEmail(), record.getTitle(), record.getContent(), event);
			}
			record.markSent(Instant.now());
			notificationRecordRepository.save(record);
		} catch (EmailDeliveryException ex) {
			handleFailure(record, event, ex.isTransientFailure(), ex.getMessage());
		} catch (RuntimeException ex) {
			handleFailure(record, event, true, ex.getMessage());
		}
	}

	private void handleFailure(NotificationRecord record, NotificationEvent event, boolean transientFailure,
			String errorMessage) {
		int nextAttempt = record.getRetryCount() + 1;
		NotificationProperties.Retry retryConfig = properties.retry();

		if (transientFailure && nextAttempt < retryConfig.maxAttempts()) {
			long delayMs = computeBackoffMs(nextAttempt, retryConfig);
			Instant nextRetryAt = Instant.now().plusMillis(delayMs);
			record.scheduleRetry(nextAttempt, nextRetryAt, errorMessage);
			notificationRecordRepository.save(record);
			log.warn("Scheduled retry attempt {}/{} for eventId={} at {} (reason: {})", nextAttempt,
					retryConfig.maxAttempts(), record.getEventId(), nextRetryAt, errorMessage);
			return;
		}

		record.markDeadLetter(nextAttempt, errorMessage);
		notificationRecordRepository.save(record);
		notificationProducer.publishToDlq(event.withAttemptCount(nextAttempt), errorMessage);
		log.error("Routed notification eventId={} to DLQ after {} attempt(s): {}", record.getEventId(), nextAttempt,
				errorMessage);
	}

	long computeBackoffMs(int attemptNumber, NotificationProperties.Retry retryConfig) {
		double factor = Math.pow(retryConfig.backoffMultiplier(), Math.max(0, attemptNumber - 1));
		return Math.round(retryConfig.initialBackoffMs() * factor);
	}
}
