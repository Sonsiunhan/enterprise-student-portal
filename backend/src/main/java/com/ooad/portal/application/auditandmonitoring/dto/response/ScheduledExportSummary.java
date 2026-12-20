package com.ooad.portal.application.auditandmonitoring.dto.response;

import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import java.time.Instant;

/**
 * Summary metadata produced by the 8-hour scheduled automatic log export job
 * (UC07).
 *
 * @author @Sonsiunhan
 */
public record ScheduledExportSummary(Long storedFileId, String fileName, ExportFormat format, int recordCount,
		Instant windowStart, Instant windowEnd, Instant exportedAt) {
}
