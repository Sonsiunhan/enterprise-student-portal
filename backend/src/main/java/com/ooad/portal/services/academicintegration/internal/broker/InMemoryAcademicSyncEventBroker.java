package com.ooad.portal.services.academicintegration.internal.broker;

import com.ooad.portal.services.academicintegration.internal.AcademicSyncWorker;
import com.ooad.portal.services.academicintegration.internal.config.AcademicSyncProperties;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * In-memory fallback {@link AcademicSyncEventBroker} used in {@code test}
 * profile or when Kafka publishing is disabled, dispatching directly to
 * {@link AcademicSyncWorker} without requiring an external Kafka broker.
 *
 * @author @Sonsiunhan
 */
@Component
@ConditionalOnProperty(prefix = "app.academic-sync.kafka", name = "enabled", havingValue = "false")
@EnableConfigurationProperties(AcademicSyncProperties.class)
public class InMemoryAcademicSyncEventBroker implements AcademicSyncEventBroker {

	private final AcademicSyncWorker academicSyncWorker;
	private final List<AcademicSyncJobEvent> publishedJobs = new CopyOnWriteArrayList<>();

	public InMemoryAcademicSyncEventBroker(AcademicSyncWorker academicSyncWorker) {
		this.academicSyncWorker = academicSyncWorker;
	}

	@Override
	public void publishSyncJob(AcademicSyncJobEvent event) {
		publishedJobs.add(event);
		academicSyncWorker.processSyncJob(event);
	}

	public List<AcademicSyncJobEvent> getPublishedJobs() {
		return List.copyOf(publishedJobs);
	}

	public void clear() {
		publishedJobs.clear();
	}
}
