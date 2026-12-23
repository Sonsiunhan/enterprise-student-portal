package com.ooad.portal.services.academicintegration.dto.response;

import java.time.Instant;

/**
 * Acknowledgement returned when an asynchronous academic synchronization job is
 * accepted and enqueued onto {@code Middleware.EventStreaming} (UC19, [9],
 * [10]).
 *
 * @author @Sonsiunhan
 */
public record SyncJobAccepted(String jobId, String semester, String status, Instant acceptedAt) {
}
