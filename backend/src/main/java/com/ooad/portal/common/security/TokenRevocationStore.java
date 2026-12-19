package com.ooad.portal.common.security;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * In-memory revocation store tracking logged-out JWT IDs ({@code jti}) until
 * their natural expiration.
 *
 * @author @Sonsiunhan
 */
@Component
public class TokenRevocationStore {

	private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

	public void revoke(String jti, Instant expiresAt) {
		if (jti == null || expiresAt == null) {
			return;
		}
		evictExpired(Instant.now());
		revokedTokens.put(jti, expiresAt);
	}

	public boolean isRevoked(String jti, Instant now) {
		if (jti == null) {
			return false;
		}
		Instant expiresAt = revokedTokens.get(jti);
		if (expiresAt == null) {
			return false;
		}
		if (expiresAt.isBefore(now)) {
			revokedTokens.remove(jti);
			return false;
		}
		return true;
	}

	private void evictExpired(Instant now) {
		revokedTokens.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
	}
}
