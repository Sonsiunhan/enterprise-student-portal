package com.ooad.portal.application.auditandmonitoring.internal;

import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed configuration properties for periodic and on-demand audit log exports
 * ({@code app.monitoring.export.*}).
 *
 * @author @Sonsiunhan
 */
@ConfigurationProperties(prefix = "app.monitoring.export")
record MonitoringExportProperties(boolean scheduledEnabled, long intervalMs, ExportFormat format, int maxRows) {

	MonitoringExportProperties {
		if (intervalMs <= 0) {
			intervalMs = 28_800_000L;
		}
		if (format == null) {
			format = ExportFormat.CSV;
		}
		if (maxRows <= 0) {
			maxRows = 50_000;
		}
	}
}
