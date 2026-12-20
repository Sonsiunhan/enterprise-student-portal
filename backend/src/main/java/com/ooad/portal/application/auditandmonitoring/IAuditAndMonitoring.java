package com.ooad.portal.application.auditandmonitoring;

import com.ooad.portal.application.auditandmonitoring.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.CreateIncidentRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import com.ooad.portal.application.auditandmonitoring.dto.request.UpdateIncidentStatusRequest;
import com.ooad.portal.application.auditandmonitoring.dto.response.AuditLogResponse;
import com.ooad.portal.application.auditandmonitoring.dto.response.ExportResult;
import com.ooad.portal.application.auditandmonitoring.dto.response.IncidentRecordResponse;
import com.ooad.portal.application.auditandmonitoring.dto.response.ScheduledExportSummary;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.systemmonitoring.IncidentSeverity;
import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import org.springframework.data.domain.Pageable;

/**
 * Public facade interface for {@code Application.AuditAndMonitoring} covering
 * audit log filtering, incident management, on-demand CSV/XLSX export, and the
 * 8-hour scheduled automatic log export job (UC07, UC08, [7]).
 *
 * @author @Sonsiunhan
 */
public interface IAuditAndMonitoring {

	/**
	 * Queries append-only audit logs using multi-criteria filters.
	 *
	 * @author @Sonsiunhan
	 */
	PageResponse<AuditLogResponse> queryAuditLogs(AuditLogFilterRequest filter, Pageable pageable);

	/**
	 * Lists tracked incidents optionally filtered by status and severity.
	 *
	 * @author @Sonsiunhan
	 */
	PageResponse<IncidentRecordResponse> listIncidents(IncidentStatus status, IncidentSeverity severity,
			Pageable pageable);

	/**
	 * Records a new operational or security incident linked optionally to an audit
	 * log entry and assignee.
	 *
	 * @author @Sonsiunhan
	 */
	IncidentRecordResponse createIncident(CreateIncidentRequest request);

	/**
	 * Updates the workflow status and resolution note of an existing incident.
	 *
	 * @author @Sonsiunhan
	 */
	IncidentRecordResponse updateIncidentStatus(Long incidentId, UpdateIncidentStatusRequest request);

	/**
	 * Exports filtered audit logs in CSV or XLSX format for download (UC08).
	 *
	 * @author @Sonsiunhan
	 */
	ExportResult exportAuditLogs(AuditLogFilterRequest filter, ExportFormat format);

	/**
	 * Executes the 8-hour periodic log export window and archives the generated
	 * file in object storage under {@code LOG_EXPORT} (UC07).
	 *
	 * @author @Sonsiunhan
	 */
	ScheduledExportSummary runScheduledLogExport();
}
