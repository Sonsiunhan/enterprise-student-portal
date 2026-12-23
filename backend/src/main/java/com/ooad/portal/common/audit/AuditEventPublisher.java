package com.ooad.portal.common.audit;

/**
 * Cross-cutting asynchronous audit event publishing SPI consumed by lower
 * layers ({@code Common.Security}, {@code Services.AcademicIntegration}) and
 * implemented by {@code LogIngestionThread} inside
 * {@code Application.AuditAndSync}. Implementations must never block caller
 * threads or propagate persistence failures to business flows (UC07, [9]).
 *
 * @author @Sonsiunhan
 */
public interface AuditEventPublisher {

	/**
	 * Publishes an append-only audit event for asynchronous ingestion.
	 *
	 * @author @Sonsiunhan
	 */
	void recordAsync(AuditEventCommand command);
}
