package com.ooad.portal.services.notification.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import com.ooad.portal.services.notification.NotificationRecord;
import com.ooad.portal.services.notification.NotificationStatus;
import com.ooad.portal.services.notification.internal.broker.InMemoryNotificationEventBroker;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link NotificationProxy} covering persistence-first
 * dispatching and owner-only read-state transitions.
 *
 * @author @Sonsiunhan
 */
class NotificationProxyTests {

	private NotificationRecordRepository repository;
	private InMemoryNotificationEventBroker broker;
	private NotificationProxy proxy;

	@BeforeEach
	void setUp() {
		repository = mock(NotificationRecordRepository.class);
		broker = new InMemoryNotificationEventBroker();
		NotificationProducer producer = new NotificationProducer(broker);
		proxy = new NotificationProxy(repository, producer);
	}

	@Test
	void sendPersistsPendingRecordAndPublishesEvent() {
		when(repository.save(any(NotificationRecord.class))).thenAnswer(inv -> inv.getArgument(0));

		NotificationCommand command = new NotificationCommand(10L, "student@portal.edu.vn",
				NotificationEventType.TASK_ASSIGNED, NotificationChannel.BOTH, "Bài tập mới",
				"Giảng viên đã giao bài tập cho lớp SE101.", "ASSIGNMENT", 77L);

		NotificationRecord saved = proxy.send(command);

		assertThat(saved.getStatus()).isEqualTo(NotificationStatus.PENDING);
		assertThat(saved.getEventId()).isNotBlank();
		assertThat(broker.getPublishedEvents()).hasSize(1);
		assertThat(broker.getPublishedEvents().getFirst().eventId()).isEqualTo(saved.getEventId());
		verify(repository).save(any(NotificationRecord.class));
	}

	@Test
	void markAsReadAllowsOwnerAndRejectsOtherUsers() {
		NotificationRecord record = new NotificationRecord("evt-owner-1", 10L, "student@portal.edu.vn",
				NotificationEventType.GROUP_INVITATION_SENT, NotificationChannel.IN_APP, "Lời mời vào nhóm",
				"Bạn được mời tham gia nhóm 1.", "GROUP_INVITATION", 5L);
		when(repository.findById(100L)).thenReturn(Optional.of(record));
		when(repository.save(any(NotificationRecord.class))).thenAnswer(inv -> inv.getArgument(0));

		assertThatThrownBy(() -> proxy.markAsRead(100L, 99L)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.FORBIDDEN);

		NotificationRecord updated = proxy.markAsRead(100L, 10L);
		assertThat(updated.isRead()).isTrue();
		assertThat(updated.getReadAt()).isNotNull();
	}
}
