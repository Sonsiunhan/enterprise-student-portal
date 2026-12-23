package com.ooad.portal.domain.accountmanagement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Persisted revoked JWT token identifier enabling stateless multi-replica
 * logout enforcement across {@code Application Server} instances ([10] §2.5).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "revoked_tokens")
public class RevokedToken {

	@Id
	@Column(name = "jti", nullable = false, length = 128)
	private String jti;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "revoked_at", nullable = false)
	private Instant revokedAt;

	protected RevokedToken() {
	}

	public RevokedToken(String jti, Instant expiresAt, Instant revokedAt) {
		this.jti = jti;
		this.expiresAt = expiresAt;
		this.revokedAt = revokedAt;
	}

	public String getJti() {
		return jti;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public Instant getRevokedAt() {
		return revokedAt;
	}
}
