package com.ooad.portal.application.auditandmonitoring.internal;

import com.ooad.portal.application.auditandmonitoring.dto.response.ScheduledExportSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled background worker that exports audit logs automatically every 8
 * hours into object storage ({@code FilePurpose.LOG_EXPORT}, UC07).
 *
 * @author @Sonsiunhan
 */
@Component
@ConditionalOnProperty(prefix = "app.monitoring.export", name = "scheduled-enabled", havingValue = "true", matchIfMissing = true)
class ScheduledLogExportJob {

	private static final Logger log = LoggerFactory.getLogger(ScheduledLogExportJob.class);

	private final LogReportExportService logReportExportService;

	ScheduledLogExportJob(LogReportExportService logReportExportService) {
		this.logReportExportService = logReportExportService;
	}

	/**
	 * Executes the periodic 8-hour audit log snapshot export without propagating
	 * exceptions to the scheduler thread.
	 *
	 * @author @Sonsiunhan
	 */
	@Scheduled(fixedRateString = "${app.monitoring.export.interval-ms:28800000}", initialDelayString = "${app.monitoring.export.interval-ms:28800000}")
	void exportPeriodicAuditLogs() {
		try {
			ScheduledExportSummary summary = logReportExportService.runScheduledLogExport();
			log.info("Scheduled 8-hour audit log export completed: fileId={} fileName={} records={}",
					summary.storedFileId(), summary.fileName(), summary.recordCount());
		} catch (Exception ex) {
			log.error("Scheduled 8-hour audit log export failed", ex);
		}
	}
}
