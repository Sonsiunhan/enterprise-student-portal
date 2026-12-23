package com.ooad.portal.services.academicintegration.internal.broker;

import java.time.Instant;

/**
 * Event payload published onto {@code academic.sync.jobs} to trigger background
 * semester synchronization in {@code AcademicSyncWorkerProcess} ([9], [10]).
 *
 * @author @Sonsiunhan
 */
public record AcademicSyncJobEvent(String jobId, String semester, Long actorUserId, String sourceIp,
		Instant requestedAt) {
}
