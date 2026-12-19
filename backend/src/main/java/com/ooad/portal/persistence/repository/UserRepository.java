package com.ooad.portal.persistence.repository;

import com.ooad.portal.domain.accountmanagement.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link User} accounts.
 *
 * @author @Sonsiunhan
 */
public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);
}
