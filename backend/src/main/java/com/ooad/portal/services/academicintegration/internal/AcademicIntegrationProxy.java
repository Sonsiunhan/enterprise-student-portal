package com.ooad.portal.services.academicintegration.internal;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.services.academicintegration.IAcademicIntegration;
import com.ooad.portal.services.academicintegration.dto.response.SyncJobAccepted;
import com.ooad.portal.services.academicintegration.dto.response.SyncResult;
import com.ooad.portal.services.academicintegration.internal.broker.AcademicSyncEventBroker;
import com.ooad.portal.services.academicintegration.internal.broker.AcademicSyncJobEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Subsystem proxy implementing {@link IAcademicIntegration} and delegating
 * synchronous and Kafka-backed asynchronous synchronization to
 * {@link AcademicSyncWorker}, {@link AcademicSyncEventBroker}, and
 * {@link AcademicDataSyncService} ([7], [9], [10]).
 *
 * @author @Sonsiunhan
 */
@Service
class AcademicIntegrationProxy implements IAcademicIntegration {

	private final AcademicDataSyncService academicDataSyncService;
	private final AcademicSyncWorker academicSyncWorker;
	private final AcademicSyncEventBroker academicSyncEventBroker;

	AcademicIntegrationProxy(AcademicDataSyncService academicDataSyncService, AcademicSyncWorker academicSyncWorker,
			AcademicSyncEventBroker academicSyncEventBroker) {
		this.academicDataSyncService = academicDataSyncService;
		this.academicSyncWorker = academicSyncWorker;
		this.academicSyncEventBroker = academicSyncEventBroker;
	}

	@Override
	public SyncResult syncAcademicData(String semester, Long actorUserId, String sourceIp) {
		AcademicSyncJobEvent event = new AcademicSyncJobEvent(UUID.randomUUID().toString(), semester, actorUserId,
				sourceIp, Instant.now());
		return academicSyncWorker.processSyncJob(event);
	}

	@Override
	public SyncJobAccepted enqueueSyncJob(String semester, Long actorUserId, String sourceIp) {
		if (semester == null || semester.isBlank()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mã học kỳ đồng bộ không được để trống");
		}
		String trimmedSemester = semester.trim();
		String jobId = UUID.randomUUID().toString();
		Instant acceptedAt = Instant.now();
		AcademicSyncJobEvent event = new AcademicSyncJobEvent(jobId, trimmedSemester, actorUserId, sourceIp,
				acceptedAt);
		academicSyncEventBroker.publishSyncJob(event);
		return new SyncJobAccepted(jobId, trimmedSemester, "ACCEPTED", acceptedAt);
	}

	@Override
	public List<String> listAvailableSemesters() {
		return academicDataSyncService.listAvailableSemesters();
	}

	@Override
	public List<SyncResult> getRecentSyncHistory() {
		return academicDataSyncService.getRecentSyncHistory();
	}
}
