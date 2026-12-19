package com.ooad.portal.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying {@link JwtTokenService} and
 * {@link TokenRevocationStore}.
 *
 * @author @Sonsiunhan
 */
class JwtTokenServiceTests {

	private static final String SECRET = "unit-test-secret-key-at-least-32-bytes-long-for-hs256!";

	@Test
	void generatesAndParsesValidToken() {
		JwtTokenService service = new JwtTokenService(new JwtProperties(SECRET, 3600_000L, 60L));
		Instant now = Instant.now();

		String token = service.generateAccessToken(42L, "admin@portal.local", "ADMIN", now);
		Optional<JwtTokenService.ParsedToken> parsed = service.parseToken(token);

		assertThat(parsed).isPresent();
		assertThat(parsed.get().userId()).isEqualTo(42L);
		assertThat(parsed.get().email()).isEqualTo("admin@portal.local");
		assertThat(parsed.get().roleCode()).isEqualTo("ADMIN");
		assertThat(parsed.get().jti()).isNotBlank();
	}

	@Test
	void rejectsTamperedOrExpiredTokens() {
		JwtTokenService service = new JwtTokenService(new JwtProperties(SECRET, 1000L, 60L));
		JwtTokenService otherSecretService = new JwtTokenService(
				new JwtProperties("another-different-secret-key-at-least-32-bytes-long!!", 3600_000L, 60L));

		String expired = service.generateAccessToken(1L, "user@portal.local", "STUDENT",
				Instant.now().minusSeconds(120));
		String wrongSig = otherSecretService.generateAccessToken(1L, "user@portal.local", "STUDENT", Instant.now());

		assertThat(service.parseToken(expired)).isEmpty();
		assertThat(service.parseToken(wrongSig)).isEmpty();
		assertThat(service.parseToken("not-a-jwt")).isEmpty();
	}

	@Test
	void tracksRevokedTokenUntilExpiration() {
		TokenRevocationStore store = new TokenRevocationStore();
		Instant now = Instant.now();
		store.revoke("jti-123", now.plusSeconds(60));

		assertThat(store.isRevoked("jti-123", now)).isTrue();
		assertThat(store.isRevoked("jti-123", now.plusSeconds(120))).isFalse();
	}
}
