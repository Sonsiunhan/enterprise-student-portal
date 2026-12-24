package com.ooad.portal.services.academicintegration.internal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.persistence.repository.services.AcademicSyncLockRepository;
import com.ooad.portal.services.academicintegration.AcademicSyncLock;
import com.ooad.portal.services.academicintegration.dto.response.SyncResult;
import com.ooad.portal.services.academicintegration.internal.broker.AcademicSyncJobEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Background worker representing {@code AcademicSyncWorkerProcess} ([9], [10]).
 * Consumes {@code academic.sync.jobs} from Apache Kafka and enforces a
 * distributed PostgreSQL per-semester lock ({@code academic_sync_locks}) so
 * multiple worker replicas never synchronize the same semester concurrently
 * ([9] §2.8.3, [10] §2.5).
 *
 * @author @Sonsiunhan
 */
@Component
public class AcademicSyncWorker {

	private static final Logger log = LoggerFactory.getLogger(AcademicSyncWorker.class);
	private static final Duration LOCK_TTL = Duration.ofMinutes(10);

	private final AcademicDataSyncService academicDataSyncService;
	private final ObjectMapper objectMapper;
	private final AcademicSyncLockRepository syncLockRepository;
	private final TransactionTemplate requiresNewTx;
	private final ConcurrentHashMap<String, ReentrantLock> localSemesterLocks = new ConcurrentHashMap<>();

	@Autowired
	public AcademicSyncWorker(AcademicDataSyncService academicDataSyncService, ObjectMapper objectMapper,
			AcademicSyncLockRepository syncLockRepository, PlatformTransactionManager transactionManager) {
		this.academicDataSyncService = academicDataSyncService;
		this.objectMapper = objectMapper;
		this.syncLockRepository = syncLockRepository;
		TransactionTemplate template = new TransactionTemplate(transactionManager);
		template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
		this.requiresNewTx = template;
	}

	public AcademicSyncWorker(AcademicDataSyncService academicDataSyncService, ObjectMapper objectMapper) {
		this.academicDataSyncService = academicDataSyncService;
		this.objectMapper = objectMapper;
		this.syncLockRepository = null;
		this.requiresNewTx = null;
	}

	/**
	 * Kafka consumer entry point for asynchronous academic synchronization jobs.
	 *
	 * @author @Sonsiunhan
	 */
	@KafkaListener(topics = "${app.academic-sync.kafka.topic:academic.sync.jobs}", groupId = "${app.academic-sync.kafka.group-id:portal-academic-sync-worker}", autoStartup = "${app.academic-sync.kafka.consumer-enabled:${app.academic-sync.kafka.enabled:true}}")
	public void onSyncJobMessage(String payload) {
		AcademicSyncJobEvent event;
		try {
			event = objectMapper.readValue(payload, AcademicSyncJobEvent.class);
		} catch (JsonProcessingException ex) {
			log.error("Failed to deserialize academic sync job payload: {}", payload, ex);
			return;
		}
		processSyncJob(event);
	}

	/**
	 * Processes a single synchronization job guarded by both a fast local lock and
	 * a PostgreSQL distributed lock row per semester.
	 *
	 * @author @Sonsiunhan
	 */
	public SyncResult processSyncJob(AcademicSyncJobEvent event) {
		if (event == null || event.semester() == null || event.semester().isBlank()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mã học kỳ đồng bộ không được để trống");
		}
		String semesterKey = event.semester().trim().toUpperCase(Locale.ROOT);
		String ownerJobId = (event.jobId() != null && !event.jobId().isBlank())
				? event.jobId()
				: UUID.randomUUID().toString();

		ReentrantLock localLock = localSemesterLocks.computeIfAbsent(semesterKey, ignored -> new ReentrantLock());
		if (!localLock.tryLock()) {
			log.warn("Rejected concurrent academic sync jobId={} because semester={} is already syncing locally",
					ownerJobId, semesterKey);
			throw new BusinessException(ErrorCode.CONFLICT,
					"Học kỳ " + event.semester().trim() + " đang được đồng bộ bởi một tiến trình khác");
		}

		boolean distributedLockAcquired = false;
		try {
			if (syncLockRepository != null && requiresNewTx != null) {
				distributedLockAcquired = acquireDistributedLock(semesterKey, ownerJobId);
				if (!distributedLockAcquired) {
					log.warn(
							"Rejected concurrent academic sync jobId={} because semester={} holds an active distributed lock",
							ownerJobId, semesterKey);
					throw new BusinessException(ErrorCode.CONFLICT,
							"Học kỳ " + event.semester().trim() + " đang được đồng bộ bởi một tiến trình khác");
				}
			}
			return academicDataSyncService.syncAcademicData(event.semester(), event.actorUserId(), event.sourceIp());
		} finally {
			if (distributedLockAcquired) {
				releaseDistributedLock(semesterKey, ownerJobId);
			}
			localLock.unlock();
		}
	}

	private boolean acquireDistributedLock(String semesterKey, String ownerJobId) {
		try {
			return Boolean.TRUE.equals(requiresNewTx.execute(status -> {
				Instant now = Instant.now();
				syncLockRepository.deleteExpiredLock(semesterKey, now);
				if (syncLockRepository.existsById(semesterKey)) {
					return false;
				}
				syncLockRepository.saveAndFlush(new AcademicSyncLock(semesterKey, ownerJobId, now, now.plus(LOCK_TTL)));
				return true;
			}));
		} catch (DataIntegrityViolationException ex) {
			return false;
		}
	}

	private void releaseDistributedLock(String semesterKey, String ownerJobId) {
		try {
			requiresNewTx.executeWithoutResult(status -> syncLockRepository.releaseLock(semesterKey, ownerJobId));
		} catch (RuntimeException ex) {
			log.error("Failed to release distributed sync lock for semester={} ownerJobId={}", semesterKey, ownerJobId,
					ex);
		}
	}
}
