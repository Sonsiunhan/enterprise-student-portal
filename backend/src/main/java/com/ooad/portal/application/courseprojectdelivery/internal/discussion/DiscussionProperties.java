package com.ooad.portal.application.courseprojectdelivery.internal.discussion;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for discussion Kafka streaming (UC15).
 *
 * @author @Sonsiunhan
 */
@ConfigurationProperties(prefix = "app.discussion")
public record DiscussionProperties(Kafka kafka) {

	public DiscussionProperties {
		kafka = kafka == null ? new Kafka(true, "discussion.comments") : kafka;
	}

	public record Kafka(boolean enabled, String topic) {
		public Kafka {
			topic = (topic == null || topic.isBlank()) ? "discussion.comments" : topic;
		}
	}
}
