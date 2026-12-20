package com.ooad.portal.application.courseprojectdelivery.internal.discussion;

import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentEvent;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * In-memory fallback {@link DiscussionEventBroker} used when Kafka is disabled
 * in tests (UC15).
 *
 * @author @Sonsiunhan
 */
@Component
@ConditionalOnProperty(prefix = "app.discussion.kafka", name = "enabled", havingValue = "false")
@EnableConfigurationProperties(DiscussionProperties.class)
public class InMemoryDiscussionEventBroker implements DiscussionEventBroker {

	private final CopyOnWriteArrayList<DiscussionCommentEvent> publishedEvents = new CopyOnWriteArrayList<>();

	@Override
	public void publish(DiscussionCommentEvent event) {
		publishedEvents.add(event);
	}

	public List<DiscussionCommentEvent> getPublishedEvents() {
		return List.copyOf(publishedEvents);
	}

	public void clear() {
		publishedEvents.clear();
	}
}
