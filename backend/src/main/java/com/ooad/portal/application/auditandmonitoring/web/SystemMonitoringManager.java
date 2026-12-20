package com.ooad.portal.application.auditandmonitoring.web;

import com.ooad.portal.application.auditandmonitoring.IAuditAndMonitoring;
import com.ooad.portal.application.auditandmonitoring.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.CreateIncidentRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.UpdateIncidentStatusRequest;
import com.ooad.portal.application.auditandmonitoring.dto.response.AuditLogResponse;
import com.ooad.portal.application.auditandmonitoring.dto.response.IncidentRecordResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.systemmonitoring.IncidentSeverity;
import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing system audit log monitoring and incident tracking
 * endpoints for administrators (UC07, [7]).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/admin")
public class SystemMonitoringManager {

	private final IAuditAndMonitoring auditAndMonitoring;

	public SystemMonitoringManager(IAuditAndMonitoring auditAndMonitoring) {
		this.auditAndMonitoring = auditAndMonitoring;
	}

	/**
	 * Queries append-only audit logs using optional multi-criteria filters.
	 *
	 * @author @Sonsiunhan
	 */
	@GetMapping("/audit-logs")
	@PreAuthorize("hasAuthority('AUDIT_VIEW')")
	public ApiResponse<PageResponse<AuditLogResponse>> queryAuditLogs(@RequestParam(required = false) Instant from,
			@RequestParam(required = false) Instant to, @RequestParam(required = false) Long actorId,
			@RequestParam(required = false) String action, @RequestParam(required = false) String businessResult,
			@RequestParam(required = false) Integer responseStatus, @RequestParam(required = false) String keyword,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		int boundedSize = Math.min(Math.max(size, 1), 100);
		Pageable pageable = PageRequest.of(Math.max(page, 0), boundedSize);
		AuditLogFilterRequest filter = new AuditLogFilterRequest(from, to, actorId, action, businessResult,
				responseStatus, keyword);
		return ApiResponse.ok("Lấy danh sách nhật ký hoạt động thành công",
				auditAndMonitoring.queryAuditLogs(filter, pageable));
	}

	/**
	 * Lists tracked incidents with optional status and severity filters.
	 *
	 * @author @Sonsiunhan
	 */
	@GetMapping("/incidents")
	@PreAuthorize("hasAuthority('INCIDENT_MANAGE')")
	public ApiResponse<PageResponse<IncidentRecordResponse>> listIncidents(
			@RequestParam(required = false) IncidentStatus status,
			@RequestParam(required = false) IncidentSeverity severity, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		int boundedSize = Math.min(Math.max(size, 1), 100);
		Pageable pageable = PageRequest.of(Math.max(page, 0), boundedSize);
		return ApiResponse.ok("Lấy danh sách sự cố thành công",
				auditAndMonitoring.listIncidents(status, severity, pageable));
	}

	/**
	 * Creates a new operational or security incident record.
	 *
	 * @author @Sonsiunhan
	 */
	@PostMapping("/incidents")
	@PreAuthorize("hasAuthority('INCIDENT_MANAGE')")
	public ResponseEntity<ApiResponse<IncidentRecordResponse>> createIncident(
			@Valid @RequestBody CreateIncidentRequest request) {
		IncidentRecordResponse created = auditAndMonitoring.createIncident(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Ghi nhận sự cố thành công", created));
	}

	/**
	 * Updates the resolution workflow status and note of an existing incident.
	 *
	 * @author @Sonsiunhan
	 */
	@PatchMapping("/incidents/{incidentId}/status")
	@PreAuthorize("hasAuthority('INCIDENT_MANAGE')")
	public ApiResponse<IncidentRecordResponse> updateIncidentStatus(@PathVariable Long incidentId,
			@Valid @RequestBody UpdateIncidentStatusRequest request) {
		return ApiResponse.ok("Cập nhật trạng thái sự cố thành công",
				auditAndMonitoring.updateIncidentStatus(incidentId, request));
	}
}
