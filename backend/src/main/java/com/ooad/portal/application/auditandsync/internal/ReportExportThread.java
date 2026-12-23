package com.ooad.portal.application.auditandsync.internal;

import com.ooad.portal.application.auditandsync.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandsync.dto.response.ScheduledExportSummary;
import com.ooad.portal.common.dto.ExportFormat;
import com.ooad.portal.common.dto.ExportResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Active background worker ({@code ReportExportThread} in [9]
 * {@code MonitoringWorkerProcess}) that executes periodic 8-hour audit log
 * exports into object storage without blocking {@link LogIngestionThread}
 * (UC07).
 *
 * @author @Sonsiunhan
 */
@Component
@ConditionalOnProperty(prefix = "app.monitoring.export", name = "scheduled-enabled", havingValue = "true", matchIfMissing = true)
class ReportExportThread {

	private static final Logger log = LoggerFactory.getLogger(ReportExportThread.class);

	private final LogReportExportService logReportExportService;

	ReportExportThread(LogReportExportService logReportExportService) {
		this.logReportExportService = logReportExportService;
	}

	/**
	 * Executes the periodic 8-hour audit log snapshot export without propagating
	 * exceptions to the scheduler thread.
	 *
	 * @author @Sonsiunhan
	 */
	@Scheduled(fixedRateString = "${app.monitoring.export.interval-ms:28800000}", initialDelayString = "${app.monitoring.export.interval-ms:28800000}")
	void runPeriodicExport() {
		try {
			ScheduledExportSummary summary = logReportExportService.runScheduledLogExport();
			log.info("Scheduled 8-hour audit log export completed: fileId={} fileName={} records={}",
					summary.storedFileId(), summary.fileName(), summary.recordCount());
		} catch (Exception ex) {
			log.error("Scheduled 8-hour audit log export failed", ex);
		}
	}

	/**
	 * Executes an on-demand export task via {@link LogReportExportService}.
	 *
	 * @author @Sonsiunhan
	 */
	ExportResult executeExportTask(AuditLogFilterRequest filter, ExportFormat format) {
		return logReportExportService.exportAuditLogs(filter, format);
	}
}
