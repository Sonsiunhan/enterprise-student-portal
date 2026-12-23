package com.ooad.portal.common.security;

import com.ooad.portal.domain.accountmanagement.RevokedToken;
import com.ooad.portal.persistence.repository.accountmanagement.RevokedTokenRepository;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stateless JWT revocation store backed by PostgreSQL ({@code revoked_tokens})
 * so logged-out tokens are immediately rejected across all horizontal
 * {@code Application Server} replicas ([10] §2.5). Falls back to an in-memory
 * map only when constructed without a repository in pure unit tests.
 *
 * @author @Sonsiunhan
 */
@Component
public class TokenRevocationStore {

	private final RevokedTokenRepository revokedTokenRepository;
	private final Map<String, Instant> fallbackTokens = new ConcurrentHashMap<>();

	@Autowired
	public TokenRevocationStore(RevokedTokenRepository revokedTokenRepository) {
		this.revokedTokenRepository = revokedTokenRepository;
	}

	public TokenRevocationStore() {
		this.revokedTokenRepository = null;
	}

	@Transactional
	public void revoke(String jti, Instant expiresAt) {
		if (jti == null || expiresAt == null) {
			return;
		}
		Instant now = Instant.now();
		if (revokedTokenRepository != null) {
			revokedTokenRepository.deleteExpiredBefore(now);
			if (!revokedTokenRepository.existsById(jti)) {
				revokedTokenRepository.save(new RevokedToken(jti, expiresAt, now));
			}
			return;
		}
		evictExpired(now);
		fallbackTokens.put(jti, expiresAt);
	}

	@Transactional(readOnly = true)
	public boolean isRevoked(String jti, Instant now) {
		if (jti == null) {
			return false;
		}
		if (revokedTokenRepository != null) {
			return revokedTokenRepository.existsByJtiAndExpiresAtAfter(jti, now);
		}
		Instant expiresAt = fallbackTokens.get(jti);
		if (expiresAt == null) {
			return false;
		}
		if (expiresAt.isBefore(now)) {
			fallbackTokens.remove(jti);
			return false;
		}
		return true;
	}

	private void evictExpired(Instant now) {
		fallbackTokens.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
	}
}
