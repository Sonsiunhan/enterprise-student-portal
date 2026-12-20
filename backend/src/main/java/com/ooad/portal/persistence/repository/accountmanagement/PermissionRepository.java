package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.Permission;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Permission} records.
 *
 * @author @Sonsiunhan
 */
public interface PermissionRepository extends JpaRepository<Permission, Long> {

	Optional<Permission> findByCode(String code);

	List<Permission> findAllByIdIn(Collection<Long> ids);

	List<Permission> findAllByOrderByModuleAscCodeAsc();
}
