package com.ooad.portal.application.auditandmonitoring.internal;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Registers {@link MonitoringExportProperties} and enables Spring scheduling
 * when periodic 8-hour audit log export is active (UC07).
 *
 * @author @Sonsiunhan
 */
@Configuration
@EnableConfigurationProperties(MonitoringExportProperties.class)
class MonitoringSchedulingConfig {

	@Configuration
	@EnableScheduling
	@ConditionalOnProperty(prefix = "app.monitoring.export", name = "scheduled-enabled", havingValue = "true", matchIfMissing = true)
	static class PeriodicExportSchedulingEnabler {
	}
}
