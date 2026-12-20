package com.ooad.portal.application.accountmanagement.web;

import com.ooad.portal.application.accountmanagement.IAccountAdministration;
import com.ooad.portal.application.accountmanagement.dto.request.UpdateRolePermissionsRequest;
import com.ooad.portal.application.accountmanagement.dto.response.PermissionResponse;
import com.ooad.portal.application.accountmanagement.dto.response.RoleWithPermissionsResponse;
import com.ooad.portal.common.dto.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller managing the RBAC role-permission matrix ({@code [7]}
 * {@code AccessControlManager}, UC06).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AccessControlManager {

	private final IAccountAdministration accountAdministration;

	public AccessControlManager(IAccountAdministration accountAdministration) {
		this.accountAdministration = accountAdministration;
	}

	@GetMapping("/roles")
	@PreAuthorize("hasAuthority('RBAC_MANAGE')")
	public ApiResponse<List<RoleWithPermissionsResponse>> listRolesWithPermissions() {
		return ApiResponse.ok("Lấy danh sách vai trò và phân quyền thành công",
				accountAdministration.getAllRolesWithPermissions());
	}

	@GetMapping("/permissions")
	@PreAuthorize("hasAuthority('RBAC_MANAGE')")
	public ApiResponse<List<PermissionResponse>> listAllPermissions() {
		return ApiResponse.ok("Lấy danh mục quyền hệ thống thành công", accountAdministration.getAllPermissions());
	}

	@PutMapping("/roles/{roleId}/permissions")
	@PreAuthorize("hasAuthority('RBAC_MANAGE')")
	public ApiResponse<RoleWithPermissionsResponse> updateRolePermissions(@PathVariable Long roleId,
			@Valid @RequestBody UpdateRolePermissionsRequest request) {
		return ApiResponse.ok("Cập nhật phân quyền cho vai trò thành công",
				accountAdministration.updateRolePermissions(roleId, request));
	}
}
