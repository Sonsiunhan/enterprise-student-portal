package com.ooad.portal.services.audit.internal;

import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.systemmonitoring.AuditLog;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.services.audit.AuditEventCommand;
import com.ooad.portal.services.audit.AuditLogger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Asynchronous append-only {@link AuditLogger} persisting immutable
 * {@link AuditLog} entries in an isolated background transaction (UC07, P1-09).
 *
 * @author @Sonsiunhan
 */
@Service
class AsyncAuditLogger implements AuditLogger {

	private static final Logger log = LoggerFactory.getLogger(AsyncAuditLogger.class);

	private final AuditLogRepository auditLogRepository;
	private final UserRepository userRepository;

	AsyncAuditLogger(AuditLogRepository auditLogRepository, UserRepository userRepository) {
		this.auditLogRepository = auditLogRepository;
		this.userRepository = userRepository;
	}

	/**
	 * Persists the audit event on {@code auditLogExecutor} without blocking the
	 * caller or propagating failures.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Async("auditLogExecutor")
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void recordAsync(AuditEventCommand command) {
		if (command == null) {
			return;
		}
		try {
			User actor = command.actorId() != null ? userRepository.findById(command.actorId()).orElse(null) : null;
			AuditLog entry = new AuditLog(command.timestamp(), actor, truncate(command.action(), 100),
					truncate(command.resourceType(), 100), truncate(command.resourceId(), 100),
					truncate(command.sourceIp(), 64), command.responseStatus(), truncate(command.businessResult(), 50),
					command.details());
			auditLogRepository.save(entry);
		} catch (Exception ex) {
			log.error("Failed to persist asynchronous audit log for action={} resource={}", command.action(),
					command.resourceId(), ex);
		}
	}

	private String truncate(String value, int maxLength) {
		if (value == null || value.length() <= maxLength) {
			return value;
		}
		return value.substring(0, maxLength);
	}
}
