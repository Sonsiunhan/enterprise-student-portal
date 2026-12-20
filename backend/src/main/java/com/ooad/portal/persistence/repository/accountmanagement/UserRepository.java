package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
