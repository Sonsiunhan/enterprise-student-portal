package com.ooad.portal.persistence.repository.systemmonitoring;

import com.ooad.portal.domain.systemmonitoring.AuditLog;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Persistence repository for append-only {@link AuditLog} entries.
 *
 * @author @Sonsiunhan
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {

	Page<AuditLog> findByTimestampBetween(Instant start, Instant end, Pageable pageable);

	Page<AuditLog> findByActionAndTimestampBetween(String action, Instant start, Instant end, Pageable pageable);

	Page<AuditLog> findByActorId(Long actorId, Pageable pageable);

	List<AuditLog> findByTimestampBetweenOrderByTimestampDesc(Instant start, Instant end);
}
