package com.ooad.portal.application.accountmanagement;

import com.ooad.portal.application.accountmanagement.dto.request.AdminUpdateAccountRequest;
import com.ooad.portal.application.accountmanagement.dto.request.AdminUpdateAccountStatusRequest;
import com.ooad.portal.application.accountmanagement.dto.request.EnterpriseRegisterRequest;
import com.ooad.portal.application.accountmanagement.dto.request.EnterpriseVerificationRequest;
import com.ooad.portal.application.accountmanagement.dto.request.UpdateRolePermissionsRequest;
import com.ooad.portal.application.accountmanagement.dto.response.AdminAccountResponse;
import com.ooad.portal.application.accountmanagement.dto.response.EnterpriseProfileResponse;
import com.ooad.portal.application.accountmanagement.dto.response.PermissionResponse;
import com.ooad.portal.application.accountmanagement.dto.response.RoleWithPermissionsResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import java.util.List;
import org.springframework.data.domain.Pageable;

/**
 * Subsystem contract for account, RBAC, and enterprise verification
 * administration ({@code [7]} {@code IAccountAdministration}, UC02, UC04,
 * UC06).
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

	/**
	 * Registers a new enterprise account in {@code PENDING_VERIFICATION} state,
	 * attaches its verified legal proof file, and notifies active administrators
	 * via Kafka (UC02).
	 *
	 * @author @Sonsiunhan
	 */
	EnterpriseProfileResponse registerEnterprise(EnterpriseRegisterRequest request);

	PageResponse<EnterpriseProfileResponse> listEnterprises(EnterpriseVerificationStatus status, String keyword,
			Pageable pageable);

	EnterpriseProfileResponse getEnterpriseDetail(Long enterpriseUserId);

	/**
	 * Applies an administrative verification decision ({@code VERIFIED},
	 * {@code NEED_MORE_INFO}, or {@code REJECTED}), updates the account status, and
	 * notifies the enterprise via Kafka (UC04).
	 *
	 * @author @Sonsiunhan
	 */
	EnterpriseProfileResponse verifyEnterprise(Long enterpriseUserId, EnterpriseVerificationRequest request,
			Long adminUserId);

	/**
	 * Searches user accounts by keyword (name/email), role code, and status with
	 * pagination (UC05).
	 *
	 * @author Hieu
	 */
	PageResponse<AdminAccountResponse> searchAccounts(String keyword, String roleCode, AccountStatus status,
			Pageable pageable);

	AdminAccountResponse getAccountDetail(Long accountId);

	AdminAccountResponse updateAccount(Long accountId, AdminUpdateAccountRequest request, Long adminUserId);

	AdminAccountResponse updateAccountStatus(Long accountId, AdminUpdateAccountStatusRequest request, Long adminUserId);
}
