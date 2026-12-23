package com.ooad.portal.application.auditandsync.internal;

import com.ooad.portal.common.audit.AuditEventCommand;
import com.ooad.portal.common.audit.AuditEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Active worker component ({@code LogIngestionThread} in [9] Fig. 7) that
 * receives asynchronous audit events on {@code logIngestionExecutor} and
 * delegates persistence to {@link AuditLogger}.
 *
 * @author @Sonsiunhan
 */
@Service
class LogIngestionThread implements AuditEventPublisher {

	private final AuditLogger auditLogger;

	LogIngestionThread(AuditLogger auditLogger) {
		this.auditLogger = auditLogger;
	}

	/**
	 * Dispatches the audit event onto {@code logIngestionExecutor} without blocking
	 * callers or report-export workers.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Async("logIngestionExecutor")
	public void recordAsync(AuditEventCommand command) {
		auditLogger.persistAuditEvent(command);
	}
}
