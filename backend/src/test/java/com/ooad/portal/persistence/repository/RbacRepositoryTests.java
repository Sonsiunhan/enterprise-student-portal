package com.ooad.portal.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.persistence.config.JpaAuditingConfig;
import com.ooad.portal.persistence.repository.accountmanagement.PermissionRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Slice tests verifying RBAC matrix queries on {@link RoleRepository} and
 * {@link PermissionRepository}.
 *
 * @author @Sonsiunhan
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class RbacRepositoryTests {

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private PermissionRepository permissionRepository;

	@Test
	void findsAllSeededRolesWithPermissionsAndOrderedPermissionCatalog() {
		List<Role> roles = roleRepository.findAllByOrderByIdAsc();
		assertThat(roles).extracting(Role::getCode).containsExactly("ADMIN", "ENTERPRISE", "LECTURER", "STUDENT");
		assertThat(roles).allSatisfy(role -> assertThat(role.getPermissions()).isNotEmpty());

		List<Permission> permissions = permissionRepository.findAllByOrderByModuleAscCodeAsc();
		assertThat(permissions).hasSize(19);
		assertThat(permissions.getFirst().getModule()).isEqualTo("ACCOUNT");
	}
}
