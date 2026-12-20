package com.ooad.portal.services.notification.internal.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables Spring scheduling for
 * {@link com.ooad.portal.services.notification.internal.RetrySchedulerThread}
 * when notification retry polling is enabled.
 *
 * @author @Sonsiunhan
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "app.notification.retry", name = "enabled", havingValue = "true", matchIfMissing = true)
public class NotificationSchedulingConfig {
}
