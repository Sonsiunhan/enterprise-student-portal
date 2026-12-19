package com.ooad.portal.application.accountmanagement;

import com.ooad.portal.application.accountmanagement.dto.PermissionResponse;
import com.ooad.portal.application.accountmanagement.dto.RoleWithPermissionsResponse;
import com.ooad.portal.application.accountmanagement.dto.UpdateRolePermissionsRequest;
import java.util.List;

/**
 * Subsystem contract for account and RBAC administration ({@code [7]}
 * {@code IAccountAdministration}, UC06).
 *
 * @author @Sonsiunhan
 */
public interface IAccountAdministration {

	List<RoleWithPermissionsResponse> getAllRolesWithPermissions();

	List<PermissionResponse> getAllPermissions();

	/**
	 * Replaces the permission set of a role while protecting minimum administrative
	 * privileges on the {@code ADMIN} role.
	 *
	 * @author @Sonsiunhan
	 */
	RoleWithPermissionsResponse updateRolePermissions(Long roleId, UpdateRolePermissionsRequest request);
}
