package com.ooad.portal.application.auditandsync.internal;

import com.ooad.portal.application.auditandsync.IAuditAndMonitoring;
import com.ooad.portal.application.auditandsync.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandsync.dto.request.CreateIncidentRequest;
import com.ooad.portal.application.auditandsync.dto.request.UpdateIncidentStatusRequest;
import com.ooad.portal.application.auditandsync.dto.response.AuditLogResponse;
import com.ooad.portal.application.auditandsync.dto.response.IncidentRecordResponse;
import com.ooad.portal.application.auditandsync.dto.response.ScheduledExportSummary;
import com.ooad.portal.common.dto.ExportFormat;
import com.ooad.portal.common.dto.ExportResult;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.systemmonitoring.IncidentSeverity;
import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Subsystem proxy implementing {@link IAuditAndMonitoring} by delegating to
 * specialized internal monitoring and report export services ([7]).
 *
 * @author @Sonsiunhan
 */
@Service
class AuditAndMonitoringProxy implements IAuditAndMonitoring {

	private final SystemMonitoringService systemMonitoringService;
	private final LogReportExportService logReportExportService;

	AuditAndMonitoringProxy(SystemMonitoringService systemMonitoringService,
			LogReportExportService logReportExportService) {
		this.systemMonitoringService = systemMonitoringService;
		this.logReportExportService = logReportExportService;
	}

	@Override
	public PageResponse<AuditLogResponse> queryAuditLogs(AuditLogFilterRequest filter, Pageable pageable) {
		return systemMonitoringService.queryAuditLogs(filter, pageable);
	}

	@Override
	public PageResponse<IncidentRecordResponse> listIncidents(IncidentStatus status, IncidentSeverity severity,
			Pageable pageable) {
		return systemMonitoringService.listIncidents(status, severity, pageable);
	}

	@Override
	public IncidentRecordResponse createIncident(CreateIncidentRequest request) {
		return systemMonitoringService.createIncident(request);
	}

	@Override
	public IncidentRecordResponse updateIncidentStatus(Long incidentId, UpdateIncidentStatusRequest request) {
		return systemMonitoringService.updateIncidentStatus(incidentId, request);
	}

	@Override
	public ExportResult exportAuditLogs(AuditLogFilterRequest filter, ExportFormat format) {
		return logReportExportService.exportAuditLogs(filter, format);
	}

	@Override
	public ScheduledExportSummary runScheduledLogExport() {
		return logReportExportService.runScheduledLogExport();
	}
}
