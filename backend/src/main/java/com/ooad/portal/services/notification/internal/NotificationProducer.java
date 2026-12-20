package com.ooad.portal.services.notification.internal;

import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.internal.broker.NotificationEventBroker;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Publishes {@link NotificationEvent} messages to Kafka only after the
 * surrounding business transaction commits (preventing phantom notifications on
 * rollback).
 *
 * @author @Sonsiunhan
 */
@Component
public class NotificationProducer {

	private final NotificationEventBroker broker;

	public NotificationProducer(NotificationEventBroker broker) {
		this.broker = broker;
	}

	/**
	 * Defers event publication until {@code afterCommit} when an active transaction
	 * exists; publishes immediately otherwise.
	 *
	 * @author @Sonsiunhan
	 */
	public void publishAfterCommit(NotificationEvent event) {
		if (TransactionSynchronizationManager.isSynchronizationActive()
				&& TransactionSynchronizationManager.isActualTransactionActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					broker.publishEvent(event);
				}
			});
			return;
		}
		broker.publishEvent(event);
	}

	/**
	 * Routes a permanently failed or retry-exhausted event to the Dead Letter
	 * Queue.
	 *
	 * @author @Sonsiunhan
	 */
	public void publishToDlq(NotificationEvent event, String failureReason) {
		broker.publishToDlq(event, failureReason);
	}
}
