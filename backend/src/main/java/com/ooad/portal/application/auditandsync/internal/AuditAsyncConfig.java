package com.ooad.portal.application.auditandsync.internal;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Configures isolated thread-pool executors for {@link LogIngestionThread} and
 * {@link ReportExportThread} inside {@code MonitoringWorkerProcess} so report
 * export workloads never block asynchronous audit log ingestion, and full audit
 * buffers apply non-blocking drop/throttle rather than exhausting JVM memory or
 * blocking HTTP request threads ([9] §2.7.3, UC07).
 *
 * @author @Sonsiunhan
 */
@Configuration
@EnableAsync
public class AuditAsyncConfig {

	private static final Logger log = LoggerFactory.getLogger(AuditAsyncConfig.class);
	private final AtomicLong droppedAuditEventCount = new AtomicLong();

	/**
	 * Bounded executor dedicated to {@link LogIngestionThread} writes with
	 * non-blocking overflow shedding so full buffers never exhaust memory or block
	 * HTTP worker threads ([9] §2.7.3).
	 *
	 * @author @Sonsiunhan
	 */
	@Bean(name = {"logIngestionExecutor", "auditLogExecutor"})
	public Executor logIngestionExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(2);
		executor.setMaxPoolSize(4);
		executor.setQueueCapacity(500);
		executor.setThreadNamePrefix("log-ingestion-");
		executor.setRejectedExecutionHandler((task, pool) -> {
			long dropped = droppedAuditEventCount.incrementAndGet();
			log.warn("LogIngestionThread buffer full (queueCapacity=500); throttled/dropped audit task #{}", dropped);
		});
		executor.initialize();
		return executor;
	}

	/**
	 * Bounded executor dedicated to {@link ReportExportThread} workloads, isolated
	 * from {@link #logIngestionExecutor()}.
	 *
	 * @author @Sonsiunhan
	 */
	@Bean(name = "reportExportExecutor")
	public Executor reportExportExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(1);
		executor.setMaxPoolSize(2);
		executor.setQueueCapacity(50);
		executor.setThreadNamePrefix("report-export-");
		executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
		executor.initialize();
		return executor;
	}

	long getDroppedAuditEventCount() {
		return droppedAuditEventCount.get();
	}
}
