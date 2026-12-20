package com.ooad.portal.services.audit;

/**
 * Public asynchronous audit logging port exposed by {@code Services.Audit}.
 * Implementations must never block caller threads or propagate persistence
 * failures to business flows (UC07, P1-09).
 *
 * @author @Sonsiunhan
 */
public interface AuditLogger {

	/**
	 * Records an append-only audit event asynchronously.
	 *
	 * @author @Sonsiunhan
	 */
	void recordAsync(AuditEventCommand command);
}
