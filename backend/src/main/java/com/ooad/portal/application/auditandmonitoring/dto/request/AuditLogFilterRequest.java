package com.ooad.portal.application.auditandmonitoring.dto.request;

import java.time.Instant;

/**
 * Multi-criteria filter for querying or exporting append-only audit logs (UC07,
 * UC08).
 *
 * @author @Sonsiunhan
 */
public record AuditLogFilterRequest(Instant from, Instant to, Long actorId, String action, String businessResult,
		Integer responseStatus, String keyword) {

	public static AuditLogFilterRequest between(Instant from, Instant to) {
		return new AuditLogFilterRequest(from, to, null, null, null, null, null);
	}
}
