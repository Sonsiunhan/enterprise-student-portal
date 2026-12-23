package com.ooad.portal.common.dto;

import java.time.Instant;

/**
 * Generated report artifact containing binary content, MIME metadata, and
 * record count (UC08, [7]).
 *
 * @author @Sonsiunhan
 */
public record ExportResult(String fileName, String contentType, ExportFormat format, int recordCount,
		Instant generatedAt, byte[] content) {
}
