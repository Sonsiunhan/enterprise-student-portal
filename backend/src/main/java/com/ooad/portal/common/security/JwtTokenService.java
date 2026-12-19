package com.ooad.portal.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * Issues and verifies HMAC-SHA256 signed JWT access tokens for authenticated
 * sessions (UC01, [8] §2.3.1).
 *
 * @author @Sonsiunhan
 */
@Service
public class JwtTokenService {

	private static final String CLAIM_USER_ID = "uid";
	private static final String CLAIM_ROLE = "role";

	private final JwtProperties properties;
	private final SecretKey signingKey;

	public JwtTokenService(JwtProperties properties) {
		this.properties = properties;
		byte[] keyBytes = properties.secret().getBytes(StandardCharsets.UTF_8);
		if (keyBytes.length < 32) {
			throw new IllegalArgumentException("JWT secret must be at least 32 bytes for HS256");
		}
		this.signingKey = Keys.hmacShaKeyFor(keyBytes);
	}

	/**
	 * Generates a signed JWT containing user ID, email subject, role code, and
	 * unique token ID ({@code jti}).
	 *
	 * @author @Sonsiunhan
	 */
	public String generateAccessToken(Long userId, String email, String roleCode, Instant now) {
		Instant expiresAt = now.plusMillis(properties.expirationMs());
		return Jwts.builder().id(UUID.randomUUID().toString()).subject(email).claim(CLAIM_USER_ID, userId)
				.claim(CLAIM_ROLE, roleCode).issuedAt(Date.from(now)).expiration(Date.from(expiresAt))
				.signWith(signingKey).compact();
	}

	/**
	 * Parses and validates a JWT signature and expiration timestamp.
	 *
	 * @author @Sonsiunhan
	 */
	public Optional<ParsedToken> parseToken(String token) {
		try {
			Claims claims = Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
			Long userId = claims.get(CLAIM_USER_ID, Number.class).longValue();
			String email = claims.getSubject();
			String roleCode = claims.get(CLAIM_ROLE, String.class);
			String jti = claims.getId();
			Instant expiresAt = claims.getExpiration().toInstant();
			return Optional.of(new ParsedToken(jti, userId, email, roleCode, expiresAt));
		} catch (JwtException | IllegalArgumentException | NullPointerException ex) {
			return Optional.empty();
		}
	}

	public long getExpirationSeconds() {
		return properties.expirationMs() / 1000L;
	}

	public long getInactivityTimeoutMinutes() {
		return properties.inactivityTimeoutMinutes();
	}

	public record ParsedToken(String jti, Long userId, String email, String roleCode, Instant expiresAt) {
	}
}
