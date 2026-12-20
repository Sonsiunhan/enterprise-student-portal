package com.ooad.portal.persistence.repository.services;

import com.ooad.portal.services.notification.NotificationRecord;
import com.ooad.portal.services.notification.NotificationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link NotificationRecord} entries, unread counts,
 * and bounded retry scheduling queries.
 *
 * @author @Sonsiunhan
 */
public interface NotificationRecordRepository extends JpaRepository<NotificationRecord, Long> {

	Optional<NotificationRecord> findByEventId(String eventId);

	Page<NotificationRecord> findByRecipientUserIdOrderByCreatedAtDesc(Long recipientUserId, Pageable pageable);

	long countByRecipientUserIdAndReadFalse(Long recipientUserId);

	List<NotificationRecord> findByStatusAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(NotificationStatus status,
			Instant now);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("UPDATE NotificationRecord n SET n.read = true, n.readAt = :readAt WHERE n.recipientUserId = :recipientUserId AND n.read = false")
	int markAllAsReadByRecipientUserId(@Param("recipientUserId") Long recipientUserId, @Param("readAt") Instant readAt);
}
