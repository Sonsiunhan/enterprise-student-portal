package com.ooad.portal.services.notification.internal.broker;

import com.ooad.portal.services.notification.NotificationEvent;

/**
 * Transport abstraction for publishing notification events to the primary topic
 * and Dead Letter Queue (DLQ).
 *
 * @author @Sonsiunhan
 */
public interface NotificationEventBroker {

	void publishEvent(NotificationEvent event);

	void publishToDlq(NotificationEvent event, String failureReason);
}
