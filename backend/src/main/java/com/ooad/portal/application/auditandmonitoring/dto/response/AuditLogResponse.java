package com.ooad.portal.application.auditandmonitoring.dto.response;

import java.time.Instant;

/**
 * Read-only view of an append-only audit log entry (UC07).
 *
 * @author @Sonsiunhan
 */
public record AuditLogResponse(Long id, Instant timestamp, Long actorId, String actorEmail, String actorFullName,
		String action, String resourceType, String resourceId, String sourceIp, int responseStatus,
		String businessResult, String details) {
}
