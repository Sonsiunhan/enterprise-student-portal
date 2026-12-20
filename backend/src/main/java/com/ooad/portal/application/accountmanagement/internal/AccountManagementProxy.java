package com.ooad.portal.application.accountmanagement.internal;

import com.ooad.portal.application.accountmanagement.IAccountAdministration;
import com.ooad.portal.application.accountmanagement.IAuthentication;
import com.ooad.portal.application.accountmanagement.IProfileManagement;
import com.ooad.portal.application.accountmanagement.dto.AdminAccountResponse;
import com.ooad.portal.application.accountmanagement.dto.AdminUpdateAccountRequest;
import com.ooad.portal.application.accountmanagement.dto.AdminUpdateAccountStatusRequest;
import com.ooad.portal.application.accountmanagement.dto.AuthResult;
import com.ooad.portal.application.accountmanagement.dto.AuthenticatedUserResponse;
import com.ooad.portal.application.accountmanagement.dto.ChangePasswordRequest;
import com.ooad.portal.application.accountmanagement.dto.EnterpriseProfileResponse;
import com.ooad.portal.application.accountmanagement.dto.EnterpriseRegisterRequest;
import com.ooad.portal.application.accountmanagement.dto.EnterpriseVerificationRequest;
import com.ooad.portal.application.accountmanagement.dto.LoginRequest;
import com.ooad.portal.application.accountmanagement.dto.PermissionResponse;
import com.ooad.portal.application.accountmanagement.dto.RoleWithPermissionsResponse;
import com.ooad.portal.application.accountmanagement.dto.UpdateProfileRequest;
import com.ooad.portal.application.accountmanagement.dto.UpdateRolePermissionsRequest;
import com.ooad.portal.application.accountmanagement.dto.UserProfileResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Thin package-private Subsystem Proxy (Facade + Delegation) implementing
 * {@link IAuthentication}, {@link IProfileManagement}, and
 * {@link IAccountAdministration} for {@code Application.AccountManagement} ([7]
 * §2.1, [8] §2.3.1). Delegates each responsibility to a dedicated internal
 * service so external modules can only interact via the public subsystem
 * interfaces.
 *
 * @author @Sonsiunhan
 */
@Service
class AccountManagementProxy implements IAuthentication, IProfileManagement, IAccountAdministration {

	private final AuthenticationService authenticationService;
	private final RbacManagementService rbacManagementService;
	private final EnterpriseVerificationService enterpriseVerificationService;
	private final ProfileManagementService profileManagementService;
	private final UserAccountManagementService userAccountManagementService;

	AccountManagementProxy(AuthenticationService authenticationService, RbacManagementService rbacManagementService,
			EnterpriseVerificationService enterpriseVerificationService,
			ProfileManagementService profileManagementService,
			UserAccountManagementService userAccountManagementService) {
		this.authenticationService = authenticationService;
		this.rbacManagementService = rbacManagementService;
		this.enterpriseVerificationService = enterpriseVerificationService;
		this.profileManagementService = profileManagementService;
		this.userAccountManagementService = userAccountManagementService;
	}

	@Override
	public AuthResult login(LoginRequest request) {
		return authenticationService.login(request);
	}

	@Override
	public void logout(String authorizationHeader) {
		authenticationService.logout(authorizationHeader);
	}

	@Override
	public AuthenticatedUserResponse getCurrentUser(Long userId) {
		return authenticationService.getCurrentUser(userId);
	}

	@Override
	public void changePassword(Long userId, ChangePasswordRequest request) {
		authenticationService.changePassword(userId, request);
	}

	@Override
	public List<RoleWithPermissionsResponse> getAllRolesWithPermissions() {
		return rbacManagementService.getAllRolesWithPermissions();
	}

	@Override
	public List<PermissionResponse> getAllPermissions() {
		return rbacManagementService.getAllPermissions();
	}

	@Override
	public RoleWithPermissionsResponse updateRolePermissions(Long roleId, UpdateRolePermissionsRequest request) {
		return rbacManagementService.updateRolePermissions(roleId, request);
	}

	@Override
	public EnterpriseProfileResponse registerEnterprise(EnterpriseRegisterRequest request) {
		return enterpriseVerificationService.registerEnterprise(request);
	}

	@Override
	public PageResponse<EnterpriseProfileResponse> listEnterprises(EnterpriseVerificationStatus status, String keyword,
			Pageable pageable) {
		return enterpriseVerificationService.listEnterprises(status, keyword, pageable);
	}

	@Override
	public EnterpriseProfileResponse getEnterpriseDetail(Long enterpriseUserId) {
		return enterpriseVerificationService.getEnterpriseDetail(enterpriseUserId);
	}

	@Override
	public EnterpriseProfileResponse verifyEnterprise(Long enterpriseUserId, EnterpriseVerificationRequest request,
			Long adminUserId) {
		return enterpriseVerificationService.verifyEnterprise(enterpriseUserId, request, adminUserId);
	}

	@Override
	public UserProfileResponse getProfile(Long userId) {
		return profileManagementService.getProfile(userId);
	}

	@Override
	public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
		return profileManagementService.updateProfile(userId, request);
	}

	@Override
	public PageResponse<AdminAccountResponse> searchAccounts(String keyword, String roleCode, AccountStatus status,
			Pageable pageable) {
		return userAccountManagementService.searchAccounts(keyword, roleCode, status, pageable);
	}

	@Override
	public AdminAccountResponse getAccountDetail(Long accountId) {
		return userAccountManagementService.getAccountDetail(accountId);
	}

	@Override
	public AdminAccountResponse updateAccount(Long accountId, AdminUpdateAccountRequest request, Long adminUserId) {
		return userAccountManagementService.updateAccount(accountId, request, adminUserId);
	}

	@Override
	public AdminAccountResponse updateAccountStatus(Long accountId, AdminUpdateAccountStatusRequest request,
			Long adminUserId) {
		return userAccountManagementService.updateAccountStatus(accountId, request, adminUserId);
	}
}
