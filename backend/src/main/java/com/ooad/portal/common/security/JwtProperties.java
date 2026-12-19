package com.ooad.portal.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized JWT signing and session inactivity settings.
 *
 * @author @Sonsiunhan
 */
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(String secret, long expirationMs, long inactivityTimeoutMinutes) {
}
