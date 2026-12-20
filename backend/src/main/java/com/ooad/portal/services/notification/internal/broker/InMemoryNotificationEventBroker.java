package com.ooad.portal.services.notification.internal.broker;

import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.internal.config.NotificationProperties;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * In-memory fallback {@link NotificationEventBroker} used in {@code test}
 * profile or when Kafka publishing is disabled, enabling fast deterministic CI
 * verification without an external Kafka broker.
 *
 * @author @Sonsiunhan
 */
@Component
@ConditionalOnProperty(prefix = "app.notification.kafka", name = "enabled", havingValue = "false")
@EnableConfigurationProperties(NotificationProperties.class)
public class InMemoryNotificationEventBroker implements NotificationEventBroker {

	private final List<NotificationEvent> publishedEvents = new CopyOnWriteArrayList<>();
	private final List<DlqEntry> dlqEntries = new CopyOnWriteArrayList<>();

	@Override
	public void publishEvent(NotificationEvent event) {
		publishedEvents.add(event);
	}

	@Override
	public void publishToDlq(NotificationEvent event, String failureReason) {
		dlqEntries.add(new DlqEntry(event, failureReason));
	}

	public List<NotificationEvent> getPublishedEvents() {
		return List.copyOf(publishedEvents);
	}

	public List<DlqEntry> getDlqEntries() {
		return List.copyOf(dlqEntries);
	}

	public void clear() {
		publishedEvents.clear();
		dlqEntries.clear();
	}

	public record DlqEntry(NotificationEvent event, String failureReason) {
	}
}
