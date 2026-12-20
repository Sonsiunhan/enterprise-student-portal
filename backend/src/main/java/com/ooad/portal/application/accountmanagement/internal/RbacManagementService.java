package com.ooad.portal.application.accountmanagement.internal;

import com.ooad.portal.application.accountmanagement.dto.request.UpdateRolePermissionsRequest;
import com.ooad.portal.application.accountmanagement.dto.response.PermissionResponse;
import com.ooad.portal.application.accountmanagement.dto.response.RoleWithPermissionsResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.persistence.repository.accountmanagement.PermissionRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service managing the RBAC role-permission matrix
 * while safeguarding minimum {@code ADMIN} privileges (UC06). External callers
 * MUST go through {@link IAccountAdministration}.
 *
 * @author @Sonsiunhan
 */
@Service
class RbacManagementService {

	private static final String ADMIN_ROLE_CODE = "ADMIN";
	static final Set<String> PROTECTED_ADMIN_PERMISSIONS = Set.of("RBAC_MANAGE", "USER_MANAGE", "PROFILE_MANAGE");

	private final RoleRepository roleRepository;
	private final PermissionRepository permissionRepository;

	RbacManagementService(RoleRepository roleRepository, PermissionRepository permissionRepository) {
		this.roleRepository = roleRepository;
		this.permissionRepository = permissionRepository;
	}

	@Transactional(readOnly = true)
	List<RoleWithPermissionsResponse> getAllRolesWithPermissions() {
		return roleRepository.findAllByOrderByIdAsc().stream().map(RoleWithPermissionsResponse::from).toList();
	}

	@Transactional(readOnly = true)
	List<PermissionResponse> getAllPermissions() {
		return permissionRepository.findAllByOrderByModuleAscCodeAsc().stream().map(PermissionResponse::from).toList();
	}

	/**
	 * Replaces the permission set assigned to a role while preventing removal of
	 * minimum administrative permissions from {@code ADMIN} (UC06).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	RoleWithPermissionsResponse updateRolePermissions(Long roleId, UpdateRolePermissionsRequest request) {
		Role role = roleRepository.findWithPermissionsById(roleId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy vai trò yêu cầu"));

		Set<Long> requestedIds = Set.copyOf(request.permissionIds());
		List<Permission> foundPermissions = requestedIds.isEmpty()
				? List.of()
				: permissionRepository.findAllByIdIn(requestedIds);

		if (foundPermissions.size() != requestedIds.size()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Danh sách quyền chứa mã quyền không tồn tại");
		}

		if (ADMIN_ROLE_CODE.equals(role.getCode())) {
			Set<String> updatedCodes = foundPermissions.stream().map(Permission::getCode).collect(Collectors.toSet());
			List<String> missingProtected = PROTECTED_ADMIN_PERMISSIONS.stream()
					.filter(code -> !updatedCodes.contains(code)).sorted().toList();
			if (!missingProtected.isEmpty()) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Không thể gỡ bỏ quyền quản trị tối thiểu của vai trò Quản trị viên: "
								+ String.join(", ", missingProtected));
			}
		}

		role.replacePermissions(Set.copyOf(foundPermissions));
		Role saved = roleRepository.save(role);
		return RoleWithPermissionsResponse.from(saved);
	}
}
