package com.ooad.portal.services.academicintegration.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for {@code Services.AcademicIntegration} Kafka async
 * synchronization topic and consumer group ([9], [10]).
 *
 * @author @Sonsiunhan
 */
@ConfigurationProperties(prefix = "app.academic-sync")
public record AcademicSyncProperties(Kafka kafka) {

	public AcademicSyncProperties {
		if (kafka == null) {
			kafka = new Kafka(true, "academic.sync.jobs", "portal-academic-sync-worker");
		}
	}

	public record Kafka(boolean enabled, String topic, String groupId) {
		public Kafka {
			if (topic == null || topic.isBlank()) {
				topic = "academic.sync.jobs";
			}
			if (groupId == null || groupId.isBlank()) {
				groupId = "portal-academic-sync-worker";
			}
		}
	}
}
