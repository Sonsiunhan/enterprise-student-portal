package com.ooad.portal.application.auditandmonitoring.dto.response;

import com.ooad.portal.domain.systemmonitoring.IncidentSeverity;
import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import java.time.Instant;

/**
 * Response representation of a tracked system or security incident (UC07).
 *
 * @author @Sonsiunhan
 */
public record IncidentRecordResponse(Long id, String title, String description, IncidentSeverity severity,
		IncidentStatus status, Long auditLogId, Long assignedToUserId, String assignedToEmail, String resolutionNote,
		Instant resolvedAt, Instant createdAt, Instant updatedAt) {
}
