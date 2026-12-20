package com.ooad.portal.services.audit;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable command carrying mandatory audit fields for asynchronous
 * persistence (UC07, P1-09).
 *
 * @author @Sonsiunhan
 */
public record AuditEventCommand(Instant timestamp, Long actorId, String action, String resourceType, String resourceId,
		String sourceIp, int responseStatus, String businessResult, String details) {

	public AuditEventCommand {
		timestamp = timestamp == null ? Instant.now() : timestamp;
		action = Objects.requireNonNull(action, "action must not be null");
		businessResult = Objects.requireNonNull(businessResult, "businessResult must not be null");
	}
}
