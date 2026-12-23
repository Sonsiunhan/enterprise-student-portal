package com.ooad.portal.application.auditandsync.internal;

import com.ooad.portal.common.audit.AuditEventCommand;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.systemmonitoring.AuditLog;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Control class ({@code «control» AuditLogger} from
 * {@code Application.AuditAndSync} in [9] Fig. 7) invoked by
 * {@link LogIngestionThread} to persist immutable {@link AuditLog} entries in
 * an isolated transaction (UC07).
 *
 * @author @Sonsiunhan
 */
@Component
class AuditLogger {

	private static final Logger log = LoggerFactory.getLogger(AuditLogger.class);

	private final AuditLogRepository auditLogRepository;
	private final UserRepository userRepository;

	AuditLogger(AuditLogRepository auditLogRepository, UserRepository userRepository) {
		this.auditLogRepository = auditLogRepository;
		this.userRepository = userRepository;
	}

	/**
	 * Persists the audit event in a new transaction without propagating failures.
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	void persistAuditEvent(AuditEventCommand command) {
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
