package com.ooad.portal.services.notification.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for Kafka notification topics and bounded retry
 * backoff.
 *
 * @author @Sonsiunhan
 */
@ConfigurationProperties(prefix = "app.notification")
public record NotificationProperties(Kafka kafka, Retry retry) {

	public NotificationProperties {
		kafka = kafka == null ? new Kafka(true, "notification.events", "notification.dlq") : kafka;
		retry = retry == null ? new Retry(true, 3, 2000L, 2.0d, 30000L) : retry;
	}

	public record Kafka(boolean enabled, String topic, String dlqTopic) {
		public Kafka {
			topic = (topic == null || topic.isBlank()) ? "notification.events" : topic;
			dlqTopic = (dlqTopic == null || dlqTopic.isBlank()) ? "notification.dlq" : dlqTopic;
		}
	}

	public record Retry(boolean enabled, int maxAttempts, long initialBackoffMs, double backoffMultiplier,
			long pollIntervalMs) {
		public Retry {
			maxAttempts = maxAttempts <= 0 ? 3 : maxAttempts;
			initialBackoffMs = initialBackoffMs <= 0 ? 2000L : initialBackoffMs;
			backoffMultiplier = backoffMultiplier < 1.0d ? 2.0d : backoffMultiplier;
			pollIntervalMs = pollIntervalMs <= 0 ? 30000L : pollIntervalMs;
		}
	}
}
