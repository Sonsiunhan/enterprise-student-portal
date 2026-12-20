package com.ooad.portal.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.config.JpaAuditingConfig;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationEventType;
import com.ooad.portal.services.notification.NotificationRecord;
import com.ooad.portal.services.notification.NotificationStatus;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

/**
 * JPA slice tests verifying Flyway V4 {@code notifications} schema and
 * {@link NotificationRecordRepository} queries.
 *
 * @author @Sonsiunhan
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class NotificationRecordRepositoryTests {

	@Autowired
	private NotificationRecordRepository notificationRecordRepository;

	@Autowired
	private UserRepository userRepository;

	@Test
	void savesQueriesDueRetriesMarksAllAsReadAndEnforcesUniqueEventId() {
		User seededAdmin = userRepository.findByEmailIgnoreCase("admin@portal.local").orElseThrow();
		Long userId = seededAdmin.getId();

		NotificationRecord first = new NotificationRecord("evt-repo-1", userId, seededAdmin.getEmail(),
				NotificationEventType.ENTERPRISE_REGISTERED, NotificationChannel.BOTH, "Doanh nghiệp mới đăng ký",
				"Công ty ABC vừa gửi hồ sơ xác minh.", "ENTERPRISE", 101L);

		NotificationRecord dueRetry = new NotificationRecord("evt-repo-2", userId, seededAdmin.getEmail(),
				NotificationEventType.REQUIREMENT_SUBMITTED, NotificationChannel.EMAIL, "Yêu cầu mới",
				"Cần kiểm duyệt yêu cầu #55.", "REQUIREMENT", 55L);
		dueRetry.scheduleRetry(1, Instant.now().minusSeconds(30), "SMTP timeout");

		NotificationRecord futureRetry = new NotificationRecord("evt-repo-3", userId, seededAdmin.getEmail(),
				NotificationEventType.TASK_ASSIGNED, NotificationChannel.EMAIL, "Giao bài tập mới",
				"Lớp SE101 đã có bài tập mới.", "ASSIGNMENT", 12L);
		futureRetry.scheduleRetry(1, Instant.now().plusSeconds(300), "Temporary error");

		notificationRecordRepository.saveAllAndFlush(List.of(first, dueRetry, futureRetry));

		Page<NotificationRecord> page = notificationRecordRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId,
				PageRequest.of(0, 10));
		assertThat(page.getTotalElements()).isEqualTo(3);
		assertThat(notificationRecordRepository.countByRecipientUserIdAndReadFalse(userId)).isEqualTo(3);
		assertThat(notificationRecordRepository.findByEventId("evt-repo-1")).isPresent();

		List<NotificationRecord> due = notificationRecordRepository
				.findByStatusAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(NotificationStatus.RETRYING,
						Instant.now());
		assertThat(due).extracting(NotificationRecord::getEventId).containsExactly("evt-repo-2");

		int updated = notificationRecordRepository.markAllAsReadByRecipientUserId(userId, Instant.now());
		assertThat(updated).isEqualTo(3);
		assertThat(notificationRecordRepository.countByRecipientUserIdAndReadFalse(userId)).isZero();

		NotificationRecord duplicateEvent = new NotificationRecord("evt-repo-1", userId, seededAdmin.getEmail(),
				NotificationEventType.GENERAL, NotificationChannel.IN_APP, "Trùng eventId", "Nội dung", null, null);
		assertThatThrownBy(() -> notificationRecordRepository.saveAndFlush(duplicateEvent))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
