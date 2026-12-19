package com.ooad.portal.services.notification.internal;

import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.NotificationRecord;
import com.ooad.portal.services.notification.NotificationStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled retry worker ({@code RetrySchedulerThread} in {@code [7]}) polling
 * due {@link NotificationStatus#RETRYING} records and re-dispatching them to
 * {@link NotificationConsumer}.
 *
 * @author @Sonsiunhan
 */
@Component
public class RetrySchedulerThread {

	private final NotificationRecordRepository notificationRecordRepository;
	private final NotificationConsumer notificationConsumer;

	public RetrySchedulerThread(NotificationRecordRepository notificationRecordRepository,
			NotificationConsumer notificationConsumer) {
		this.notificationRecordRepository = notificationRecordRepository;
		this.notificationConsumer = notificationConsumer;
	}

	/**
	 * Queries all {@code RETRYING} notifications whose backoff window has elapsed
	 * and re-invokes {@link NotificationConsumer#handleEvent(NotificationEvent)}.
	 *
	 * @author @Sonsiunhan
	 */
	@Scheduled(fixedDelayString = "${app.notification.retry.poll-interval-ms:30000}")
	public int processDueRetries() {
		List<NotificationRecord> dueRecords = notificationRecordRepository
				.findByStatusAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(NotificationStatus.RETRYING,
						Instant.now());
		for (NotificationRecord record : dueRecords) {
			notificationConsumer.handleEvent(record.toEvent());
		}
		return dueRecords.size();
	}
}
