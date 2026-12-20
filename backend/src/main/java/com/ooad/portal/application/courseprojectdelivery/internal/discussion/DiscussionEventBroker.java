package com.ooad.portal.application.courseprojectdelivery.internal.discussion;

import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentEvent;

/**
 * Broker abstraction decoupling discussion event publication from Apache Kafka
 * so tests can run in-memory without an external Kafka container (UC15).
 *
 * @author @Sonsiunhan
 */
public interface DiscussionEventBroker {

	void publish(DiscussionCommentEvent event);
}
