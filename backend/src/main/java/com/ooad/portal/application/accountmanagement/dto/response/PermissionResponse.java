package com.ooad.portal.application.accountmanagement.dto.response;

import com.ooad.portal.domain.accountmanagement.Permission;

/**
 * Immutable API representation of an RBAC {@link Permission}.
 *
 * @author @Sonsiunhan
 */
public record PermissionResponse(Long id, String code, String name, String module, String description) {

	public static PermissionResponse from(Permission permission) {
		return new PermissionResponse(permission.getId(), permission.getCode(), permission.getName(),
				permission.getModule(), permission.getDescription());
	}
}
