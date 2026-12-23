package com.ooad.portal.services.academicintegration.internal.broker;

/**
 * Transport abstraction for publishing asynchronous academic synchronization
 * jobs onto {@code Middleware.EventStreaming} ([9], [10]).
 *
 * @author @Sonsiunhan
 */
public interface AcademicSyncEventBroker {

	void publishSyncJob(AcademicSyncJobEvent event);
}
