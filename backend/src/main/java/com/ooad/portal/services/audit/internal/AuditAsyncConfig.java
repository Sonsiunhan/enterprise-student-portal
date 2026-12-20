package com.ooad.portal.services.audit.internal;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Configures dedicated thread-pool executor for non-blocking asynchronous audit
 * log persistence (UC07, P1-09).
 *
 * @author @Sonsiunhan
 */
@Configuration
@EnableAsync
public class AuditAsyncConfig {

	/**
	 * Bounded executor dedicated to {@link AsyncAuditLogger} writes so audit
	 * persistence never blocks HTTP worker threads.
	 *
	 * @author @Sonsiunhan
	 */
	@Bean(name = "auditLogExecutor")
	public Executor auditLogExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(2);
		executor.setMaxPoolSize(4);
		executor.setQueueCapacity(500);
		executor.setThreadNamePrefix("audit-log-");
		executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
		executor.initialize();
		return executor;
	}
}
