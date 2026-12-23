package com.ooad.portal.services.academicintegration.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.services.academicintegration.dto.response.SyncResult;
import com.ooad.portal.services.academicintegration.internal.broker.AcademicSyncJobEvent;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link AcademicSyncWorker} verifying per-semester concurrency
 * locking and Kafka payload processing (SON-19, [9], [10]).
 *
 * @author @Sonsiunhan
 */
class AcademicSyncWorkerTests {

	@Test
	void processSyncJobRejectsConcurrentSyncForSameSemester() throws Exception {
		CountDownLatch entered = new CountDownLatch(1);
		CountDownLatch release = new CountDownLatch(1);
		SyncResult expected = new SyncResult("2026-1", "SNAP-2026-1", Instant.now(), 1, 0, 2, 0, 1, 0, 2, "SUCCESS");

		AcademicDataSyncService stubSyncService = new AcademicDataSyncService(null, null, null, null, null, null, null,
				null, null) {
			@Override
			SyncResult syncAcademicData(String semester, Long actorUserId, String sourceIp) {
				entered.countDown();
				try {
					release.await(5, TimeUnit.SECONDS);
				} catch (InterruptedException ex) {
					Thread.currentThread().interrupt();
				}
				return expected;
			}
		};

		AcademicSyncWorker worker = new AcademicSyncWorker(stubSyncService,
				new ObjectMapper().findAndRegisterModules());
		ExecutorService executor = Executors.newSingleThreadExecutor();
		try {
			Future<SyncResult> firstJob = executor.submit(() -> worker
					.processSyncJob(new AcademicSyncJobEvent("job-1", "2026-1", 1L, "127.0.0.1", Instant.now())));

			assertThat(entered.await(3, TimeUnit.SECONDS)).isTrue();

			assertThatThrownBy(() -> worker
					.processSyncJob(new AcademicSyncJobEvent("job-2", "2026-1", 2L, "127.0.0.1", Instant.now())))
					.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
					.isEqualTo(ErrorCode.CONFLICT);

			release.countDown();
			assertThat(firstJob.get(5, TimeUnit.SECONDS)).isEqualTo(expected);
		} finally {
			release.countDown();
			executor.shutdownNow();
		}
	}
}
