package com.ooad.portal.services.academicintegration;

import com.ooad.portal.services.academicintegration.dto.response.SyncJobAccepted;
import com.ooad.portal.services.academicintegration.dto.response.SyncResult;
import java.util.List;

/**
 * Public facade interface for {@code Services.AcademicIntegration} handling
 * atomic synchronization of semesters, lecturers, students, and course classes
 * from the external {@code TrainingSystem} (UC19, [7], [10]).
 *
 * @author @Sonsiunhan
 */
public interface IAcademicIntegration {

	/**
	 * Fetches a candidate {@code AcademicSnapshot} for the target semester,
	 * validates all records, and atomically applies non-destructive updates.
	 *
	 * @author @Sonsiunhan
	 */
	SyncResult syncAcademicData(String semester, Long actorUserId, String sourceIp);

	/**
	 * Enqueues an asynchronous academic synchronization job onto
	 * {@code Middleware.EventStreaming} (Kafka topic {@code academic.sync.jobs}) to
	 * be processed by {@code AcademicSyncWorkerProcess} ([9], [10]).
	 *
	 * @author @Sonsiunhan
	 */
	SyncJobAccepted enqueueSyncJob(String semester, Long actorUserId, String sourceIp);

	/**
	 * Lists all semester codes available in the external training system.
	 *
	 * @author @Sonsiunhan
	 */
	List<String> listAvailableSemesters();

	/**
	 * Returns recent completed synchronization summaries in reverse chronological
	 * order.
	 *
	 * @author @Sonsiunhan
	 */
	List<SyncResult> getRecentSyncHistory();
}
