package com.ooad.portal.services.notification.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationEventType;
import com.ooad.portal.services.notification.NotificationRecord;
import com.ooad.portal.services.notification.NotificationStatus;
import com.ooad.portal.services.notification.internal.broker.InMemoryNotificationEventBroker;
import com.ooad.portal.services.notification.internal.config.NotificationProperties;
import com.ooad.portal.services.notification.internal.email.EmailDeliveryException;
import com.ooad.portal.services.notification.internal.email.EmailGateway;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link NotificationConsumer} and {@link RetrySchedulerThread}
 * verifying idempotency, exponential backoff retry scheduling, and DLQ routing.
 *
 * @author @Sonsiunhan
 */
class NotificationConsumerAndRetryTests {

	private NotificationRecordRepository repository;
	private EmailGateway emailGateway;
	private InMemoryNotificationEventBroker broker;
	private NotificationConsumer consumer;
	private RetrySchedulerThread retrySchedulerThread;

	@BeforeEach
	void setUp() {
		repository = mock(NotificationRecordRepository.class);
		emailGateway = mock(EmailGateway.class);
		broker = new InMemoryNotificationEventBroker();
		NotificationProducer producer = new NotificationProducer(broker);
		NotificationProperties properties = new NotificationProperties(
				new NotificationProperties.Kafka(false, "notification.events", "notification.dlq"),
				new NotificationProperties.Retry(false, 3, 1000L, 2.0d, 30000L));
		consumer = new NotificationConsumer(repository, emailGateway, producer, properties, new ObjectMapper());
		retrySchedulerThread = new RetrySchedulerThread(repository, consumer);
		when(repository.save(any(NotificationRecord.class))).thenAnswer(inv -> inv.getArgument(0));
	}

	@Test
	void successfulDeliveryMarksSentAndIgnoresDuplicateEvent() {
		NotificationRecord record = new NotificationRecord("evt-ok-1", 1L, "user@portal.edu.vn",
				NotificationEventType.ENTERPRISE_VERIFICATION_DECIDED, NotificationChannel.BOTH, "Hồ sơ đã duyệt",
				"Chúc mừng doanh nghiệp đã được xác minh.", "ENTERPRISE", 9L);
		when(repository.findByEventId("evt-ok-1")).thenReturn(Optional.of(record));

		consumer.handleEvent(record.toEvent());

		assertThat(record.getStatus()).isEqualTo(NotificationStatus.SENT);
		assertThat(record.getSentAt()).isNotNull();
		assertThat(broker.getDlqEntries()).isEmpty();

		// Duplicate event delivery must be idempotent
		consumer.handleEvent(record.toEvent());
		verify(emailGateway, times(1)).sendEmail(eq("user@portal.edu.vn"), any(), any(), any());
	}

	@Test
	void transientFailureSchedulesExponentialBackoffThenRoutesToDlqWhenExhausted() {
		NotificationRecord record = new NotificationRecord("evt-retry-1", 2L, "user2@portal.edu.vn",
				NotificationEventType.SUBMISSION_UPLOADED, NotificationChannel.EMAIL, "Đã nộp bài",
				"Nhóm 2 vừa nộp phiên bản v1.", "SUBMISSION", 33L);
		when(repository.findByEventId("evt-retry-1")).thenReturn(Optional.of(record));
		doThrow(EmailDeliveryException.transientError("SMTP connection timed out")).when(emailGateway).sendEmail(any(),
				any(), any(), any());

		// Attempt 1 -> RETRYING (backoff 1000ms)
		consumer.handleEvent(record.toEvent());
		assertThat(record.getStatus()).isEqualTo(NotificationStatus.RETRYING);
		assertThat(record.getRetryCount()).isEqualTo(1);
		assertThat(record.getNextRetryAt()).isAfter(Instant.now().minusSeconds(1));
		assertThat(broker.getDlqEntries()).isEmpty();

		// Attempt 2 via RetrySchedulerThread -> RETRYING (backoff 2000ms)
		when(repository.findByStatusAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(eq(NotificationStatus.RETRYING),
				any(Instant.class))).thenReturn(List.of(record));
		int processed = retrySchedulerThread.processDueRetries();
		assertThat(processed).isEqualTo(1);
		assertThat(record.getStatus()).isEqualTo(NotificationStatus.RETRYING);
		assertThat(record.getRetryCount()).isEqualTo(2);
		assertThat(broker.getDlqEntries()).isEmpty();

		// Attempt 3 -> maxAttempts (3) reached -> DEAD_LETTER + DLQ
		retrySchedulerThread.processDueRetries();
		assertThat(record.getStatus()).isEqualTo(NotificationStatus.DEAD_LETTER);
		assertThat(record.getRetryCount()).isEqualTo(3);
		assertThat(broker.getDlqEntries()).hasSize(1);
		assertThat(broker.getDlqEntries().getFirst().event().eventId()).isEqualTo("evt-retry-1");
		assertThat(broker.getDlqEntries().getFirst().failureReason()).contains("SMTP connection timed out");
	}

	@Test
	void permanentFailureRoutesImmediatelyToDlqWithoutRetry() {
		NotificationRecord record = new NotificationRecord("evt-perm-1", 3L, "invalid-email",
				NotificationEventType.GRADE_PUBLISHED, NotificationChannel.EMAIL, "Công bố điểm",
				"Giảng viên đã chấm điểm bài tập.", "EVALUATION", 44L);
		when(repository.findByEventId("evt-perm-1")).thenReturn(Optional.of(record));
		doThrow(EmailDeliveryException.permanentError("Invalid recipient email")).when(emailGateway).sendEmail(any(),
				any(), any(), any());

		consumer.handleEvent(record.toEvent());

		assertThat(record.getStatus()).isEqualTo(NotificationStatus.DEAD_LETTER);
		assertThat(record.getRetryCount()).isEqualTo(1);
		assertThat(record.getNextRetryAt()).isNull();
		assertThat(broker.getDlqEntries()).hasSize(1);
		assertThat(broker.getDlqEntries().getFirst().failureReason()).contains("Invalid recipient email");
	}

	@Test
	void inAppOnlyNotificationSkipsEmailGateway() {
		NotificationRecord record = new NotificationRecord("evt-inapp-1", 4L, null,
				NotificationEventType.GROUP_INVITATION_RESPONDED, NotificationChannel.IN_APP, "Phản hồi lời mời",
				"Sinh viên đã chấp nhận lời mời.", "GROUP_INVITATION", 19L);
		when(repository.findByEventId("evt-inapp-1")).thenReturn(Optional.of(record));

		consumer.handleEvent(record.toEvent());

		assertThat(record.getStatus()).isEqualTo(NotificationStatus.SENT);
		verify(emailGateway, never()).sendEmail(any(), any(), any(), any());
	}
}
