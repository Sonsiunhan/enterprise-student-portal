package com.ooad.portal.services.notification.internal.broker;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.internal.config.NotificationProperties;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Apache Kafka implementation of {@link NotificationEventBroker} publishing
 * serialized JSON payloads to {@code notification.events} and
 * {@code notification.dlq}.
 *
 * @author @Sonsiunhan
 */
@Component
@Profile("!test")
@ConditionalOnProperty(prefix = "app.notification.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(NotificationProperties.class)
public class KafkaNotificationEventBroker implements NotificationEventBroker {

	private static final Logger log = LoggerFactory.getLogger(KafkaNotificationEventBroker.class);

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper objectMapper;
	private final NotificationProperties properties;

	public KafkaNotificationEventBroker(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
			NotificationProperties properties) {
		this.kafkaTemplate = kafkaTemplate;
		this.objectMapper = objectMapper;
		this.properties = properties;
	}

	@Override
	public void publishEvent(NotificationEvent event) {
		String payload = serialize(event);
		String topic = properties.kafka().topic();
		kafkaTemplate.send(topic, event.eventId(), payload).whenComplete((result, ex) -> {
			if (ex != null) {
				log.error("Failed to publish notification eventId={} to topic={}", event.eventId(), topic, ex);
			}
		});
	}

	@Override
	public void publishToDlq(NotificationEvent event, String failureReason) {
		DeadLetterEnvelope envelope = new DeadLetterEnvelope(event, failureReason, Instant.now());
		String payload = serialize(envelope);
		String dlqTopic = properties.kafka().dlqTopic();
		kafkaTemplate.send(dlqTopic, event.eventId(), payload).whenComplete((result, ex) -> {
			if (ex != null) {
				log.error("Failed to publish notification eventId={} to DLQ topic={}", event.eventId(), dlqTopic, ex);
			}
		});
	}

	private String serialize(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		} catch (JsonProcessingException ex) {
			throw new IllegalStateException("Failed to serialize notification payload to JSON", ex);
		}
	}

	public record DeadLetterEnvelope(NotificationEvent event, String failureReason, Instant deadLetteredAt) {
	}
}
