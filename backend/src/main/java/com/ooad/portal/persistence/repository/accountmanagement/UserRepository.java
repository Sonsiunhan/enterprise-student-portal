package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.User;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persistence repository for {@link User} accounts.
 *
 * @author @Sonsiunhan
 */
public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	List<User> findByRole_CodeAndStatus(String roleCode, AccountStatus status);

	long countByRole_CodeAndStatus(String roleCode, AccountStatus status);

	@EntityGraph(attributePaths = "role")
	Optional<User> findWithRoleById(Long id);

	@Modifying
	@Transactional
	@Query("UPDATE User u SET u.lastActivityAt = :now WHERE u.id = :userId")
	int touchLastActivity(@Param("userId") Long userId, @Param("now") Instant now);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			UPDATE User u
			SET u.failedLoginAttempts = u.failedLoginAttempts + 1,
			    u.lockedUntil = CASE
			        WHEN (u.failedLoginAttempts + 1) >= :maxAttempts THEN :lockedUntil
			        ELSE u.lockedUntil
			    END,
			    u.version = u.version + 1
			WHERE u.id = :userId
			""")
	int incrementFailedLoginAtomically(@Param("userId") Long userId, @Param("maxAttempts") int maxAttempts,
			@Param("lockedUntil") Instant lockedUntil);

	@EntityGraph(attributePaths = "role")
	@Query("""
			SELECT u FROM User u
			WHERE (:roleCode IS NULL OR :roleCode = '' OR UPPER(u.role.code) = UPPER(:roleCode))
			  AND (:status IS NULL OR u.status = :status)
			  AND (:keyword IS NULL OR :keyword = ''
			       OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
			ORDER BY u.createdAt DESC, u.id DESC
			""")
	Page<User> searchAccounts(@Param("keyword") String keyword, @Param("roleCode") String roleCode,
			@Param("status") AccountStatus status, Pageable pageable);
}
