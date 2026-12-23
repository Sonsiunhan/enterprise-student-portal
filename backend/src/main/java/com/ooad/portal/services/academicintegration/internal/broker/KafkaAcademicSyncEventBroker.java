package com.ooad.portal.services.academicintegration.internal.broker;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.services.academicintegration.internal.config.AcademicSyncProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Apache Kafka implementation of {@link AcademicSyncEventBroker} publishing
 * serialized JSON payloads to {@code academic.sync.jobs} keyed by semester so
 * messages for the same semester are ordered per partition ([9], [10]).
 *
 * @author @Sonsiunhan
 */
@Component
@Profile("!test")
@ConditionalOnProperty(prefix = "app.academic-sync.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(AcademicSyncProperties.class)
public class KafkaAcademicSyncEventBroker implements AcademicSyncEventBroker {

	private static final Logger log = LoggerFactory.getLogger(KafkaAcademicSyncEventBroker.class);

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper objectMapper;
	private final AcademicSyncProperties properties;

	public KafkaAcademicSyncEventBroker(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
			AcademicSyncProperties properties) {
		this.kafkaTemplate = kafkaTemplate;
		this.objectMapper = objectMapper;
		this.properties = properties;
	}

	@Override
	public void publishSyncJob(AcademicSyncJobEvent event) {
		String payload = serialize(event);
		String topic = properties.kafka().topic();
		kafkaTemplate.send(topic, event.semester(), payload).whenComplete((result, ex) -> {
			if (ex != null) {
				log.error("Failed to publish academic sync jobId={} semester={} to topic={}", event.jobId(),
						event.semester(), topic, ex);
			}
		});
	}

	private String serialize(Object value) {
		try {
			return objectMapper.writeValueAsString(value);
		} catch (JsonProcessingException ex) {
			throw new IllegalStateException("Failed to serialize academic sync job payload to JSON", ex);
		}
	}
}
