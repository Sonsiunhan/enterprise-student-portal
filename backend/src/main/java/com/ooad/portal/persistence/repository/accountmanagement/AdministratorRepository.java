package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.Administrator;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Administrator} profiles.
 *
 * @author @Sonsiunhan
 */
public interface AdministratorRepository extends JpaRepository<Administrator, Long> {

	Optional<Administrator> findByAdminCode(String adminCode);
}
