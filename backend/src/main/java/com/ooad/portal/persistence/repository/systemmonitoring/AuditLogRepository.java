package com.ooad.portal.persistence.repository.systemmonitoring;

import com.ooad.portal.domain.systemmonitoring.AuditLog;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for append-only {@link AuditLog} entries.
 *
 * @author @Sonsiunhan
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

	Page<AuditLog> findByTimestampBetween(Instant start, Instant end, Pageable pageable);

	Page<AuditLog> findByActionAndTimestampBetween(String action, Instant start, Instant end, Pageable pageable);

	Page<AuditLog> findByActorId(Long actorId, Pageable pageable);
}
