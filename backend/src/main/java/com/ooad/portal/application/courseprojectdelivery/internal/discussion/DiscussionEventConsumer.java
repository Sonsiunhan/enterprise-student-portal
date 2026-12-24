package com.ooad.portal.application.courseprojectdelivery.internal.discussion;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * Consumes ordered discussion events from Kafka topic
 * {@code discussion.comments} and broadcasts them to connected STOMP WebSocket
 * subscribers on {@code /topic/channels/{channelId}} (UC15, P1-12).
 *
 * @author @Sonsiunhan
 */
@Component
public class DiscussionEventConsumer {

	private static final Logger log = LoggerFactory.getLogger(DiscussionEventConsumer.class);

	private final SimpMessagingTemplate messagingTemplate;
	private final ObjectMapper objectMapper;

	public DiscussionEventConsumer(SimpMessagingTemplate messagingTemplate, ObjectMapper objectMapper) {
		this.messagingTemplate = messagingTemplate;
		this.objectMapper = objectMapper;
	}

	@KafkaListener(topics = "${app.discussion.kafka.topic:discussion.comments}", groupId = "${app.discussion.kafka.group-id:portal-discussion-local}", autoStartup = "${app.discussion.kafka.consumer-enabled:${app.discussion.kafka.enabled:true}}")
	public void onKafkaMessage(String payload) {
		try {
			DiscussionCommentEvent event = objectMapper.readValue(payload, DiscussionCommentEvent.class);
			broadcast(event);
		} catch (JsonProcessingException ex) {
			log.error("Discarding malformed discussion JSON payload: {}", payload, ex);
		}
	}

	public void broadcast(DiscussionCommentEvent event) {
		if (event == null || event.channelId() == null) {
			return;
		}
		messagingTemplate.convertAndSend("/topic/channels/" + event.channelId(), event);
	}
}
