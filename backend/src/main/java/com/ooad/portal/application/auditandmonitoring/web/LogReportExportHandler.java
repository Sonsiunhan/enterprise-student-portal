package com.ooad.portal.application.auditandmonitoring.web;

import com.ooad.portal.application.auditandmonitoring.IAuditAndMonitoring;
import com.ooad.portal.application.auditandmonitoring.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import com.ooad.portal.application.auditandmonitoring.dto.response.ExportResult;
import java.time.Instant;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling on-demand audit log report exports in CSV or XLSX
 * formats (UC08, [7]).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/admin/audit-logs")
public class LogReportExportHandler {

	private final IAuditAndMonitoring auditAndMonitoring;

	public LogReportExportHandler(IAuditAndMonitoring auditAndMonitoring) {
		this.auditAndMonitoring = auditAndMonitoring;
	}

	/**
	 * Exports filtered audit logs as a downloadable CSV or XLSX attachment.
	 *
	 * @author @Sonsiunhan
	 */
	@GetMapping("/export")
	@PreAuthorize("hasAuthority('AUDIT_EXPORT')")
	public ResponseEntity<byte[]> exportAuditLogs(@RequestParam(defaultValue = "CSV") ExportFormat format,
			@RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to,
			@RequestParam(required = false) Long actorId, @RequestParam(required = false) String action,
			@RequestParam(required = false) String businessResult,
			@RequestParam(required = false) Integer responseStatus, @RequestParam(required = false) String keyword) {
		AuditLogFilterRequest filter = new AuditLogFilterRequest(from, to, actorId, action, businessResult,
				responseStatus, keyword);
		ExportResult result = auditAndMonitoring.exportAuditLogs(filter, format);

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.parseMediaType(result.contentType()));
		headers.setContentDisposition(ContentDisposition.attachment().filename(result.fileName()).build());
		headers.set("X-Export-Record-Count", Integer.toString(result.recordCount()));

		return ResponseEntity.ok().headers(headers).body(result.content());
	}
}
