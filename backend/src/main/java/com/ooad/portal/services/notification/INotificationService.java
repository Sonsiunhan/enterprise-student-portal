package com.ooad.portal.services.notification;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Shared technical service contract for asynchronous business notifications
 * ({@code Services.Notification} in {@code [7]}).
 *
 * @author @Sonsiunhan
 */
public interface INotificationService {

	/**
	 * Persists a notification record and schedules Kafka publication after the
	 * active transaction commits.
	 *
	 * @author @Sonsiunhan
	 */
	NotificationRecord send(NotificationCommand command);

	/**
	 * Persists and schedules multiple notifications in sequence.
	 *
	 * @author @Sonsiunhan
	 */
	List<NotificationRecord> sendBatch(List<NotificationCommand> commands);

	Page<NotificationRecord> getUserNotifications(Long recipientUserId, Pageable pageable);

	long countUnread(Long recipientUserId);

	NotificationRecord markAsRead(Long notificationId, Long requesterUserId);

	int markAllAsRead(Long requesterUserId);
}
