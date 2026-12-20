package com.ooad.portal.application.courseprojectdelivery.internal.discussion;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Apache Kafka implementation of {@link DiscussionEventBroker} publishing
 * discussion events partitioned by {@code channelId} to preserve per-channel
 * ordering (UC15, P1-12).
 *
 * @author @Sonsiunhan
 */
@Component
@ConditionalOnProperty(prefix = "app.discussion.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(DiscussionProperties.class)
public class KafkaDiscussionEventBroker implements DiscussionEventBroker {

	private static final Logger log = LoggerFactory.getLogger(KafkaDiscussionEventBroker.class);

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper objectMapper;
	private final DiscussionProperties properties;

	public KafkaDiscussionEventBroker(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
			DiscussionProperties properties) {
		this.kafkaTemplate = kafkaTemplate;
		this.objectMapper = objectMapper;
		this.properties = properties;
	}

	@Override
	public void publish(DiscussionCommentEvent event) {
		try {
			String payload = objectMapper.writeValueAsString(event);
			String key = String.valueOf(event.channelId());
			kafkaTemplate.send(properties.kafka().topic(), key, payload);
		} catch (JsonProcessingException ex) {
			log.error("Failed to serialize discussion eventId={} for channel={}", event.eventId(), event.channelId(),
					ex);
		}
	}
}
