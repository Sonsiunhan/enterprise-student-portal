package com.ooad.portal.application.accountmanagement.dto.response;

import com.ooad.portal.domain.accountmanagement.Role;
import java.util.Comparator;
import java.util.List;

/**
 * Immutable API representation of an RBAC {@link Role} along with its assigned
 * permissions ordered by module and code.
 *
 * @author @Sonsiunhan
 */
public record RoleWithPermissionsResponse(Long id, String code, String name, String description,
		List<PermissionResponse> permissions) {

	public RoleWithPermissionsResponse {
		permissions = permissions == null ? List.of() : List.copyOf(permissions);
	}

	public static RoleWithPermissionsResponse from(Role role) {
		List<PermissionResponse> sortedPermissions = role.getPermissions().stream().map(PermissionResponse::from)
				.sorted(Comparator.comparing(PermissionResponse::module).thenComparing(PermissionResponse::code))
				.toList();
		return new RoleWithPermissionsResponse(role.getId(), role.getCode(), role.getName(), role.getDescription(),
				sortedPermissions);
	}
}
