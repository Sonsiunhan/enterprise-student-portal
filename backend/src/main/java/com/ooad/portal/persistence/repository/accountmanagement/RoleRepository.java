package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Role} aggregates.
 *
 * @author @Sonsiunhan
 */
public interface RoleRepository extends JpaRepository<Role, Long> {

	Optional<Role> findByCode(String code);

	@EntityGraph(attributePaths = "permissions")
	Optional<Role> findWithPermissionsById(Long id);

	@EntityGraph(attributePaths = "permissions")
	List<Role> findAllByOrderByIdAsc();
}
