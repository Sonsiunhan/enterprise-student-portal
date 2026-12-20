package com.ooad.portal.application.accountmanagement.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Request payload for replacing the set of permissions assigned to an RBAC role
 * (UC06).
 *
 * @author @Sonsiunhan
 */
public record UpdateRolePermissionsRequest(
		@NotNull(message = "Danh sách mã quyền không được để trống") List<@NotNull(message = "ID quyền không hợp lệ") Long> permissionIds) {
}
