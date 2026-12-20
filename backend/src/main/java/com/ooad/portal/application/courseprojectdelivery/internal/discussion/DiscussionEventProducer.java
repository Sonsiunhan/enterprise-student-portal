package com.ooad.portal.application.courseprojectdelivery.internal.discussion;

import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Publishes {@link DiscussionCommentEvent} to Kafka only after the surrounding
 * database transaction commits (Persist-before-Publish, UC15, P1-12).
 *
 * @author @Sonsiunhan
 */
@Component
public class DiscussionEventProducer {

	private final DiscussionEventBroker broker;

	public DiscussionEventProducer(DiscussionEventBroker broker) {
		this.broker = broker;
	}

	public void publishAfterCommit(DiscussionCommentEvent event) {
		if (TransactionSynchronizationManager.isSynchronizationActive()
				&& TransactionSynchronizationManager.isActualTransactionActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					broker.publish(event);
				}
			});
			return;
		}
		broker.publish(event);
	}
}
