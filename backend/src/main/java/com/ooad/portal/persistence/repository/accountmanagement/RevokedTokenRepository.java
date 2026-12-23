package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.RevokedToken;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for revoked JWT IDs supporting stateless horizontal
 * scaling ([10] §2.5).
 *
 * @author @Sonsiunhan
 */
public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {

	boolean existsByJtiAndExpiresAtAfter(String jti, Instant now);

	@Modifying
	@Query("DELETE FROM RevokedToken t WHERE t.expiresAt < :now")
	int deleteExpiredBefore(@Param("now") Instant now);
}
