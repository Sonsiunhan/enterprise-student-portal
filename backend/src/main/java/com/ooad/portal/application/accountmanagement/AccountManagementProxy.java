package com.ooad.portal.application.accountmanagement;

import com.ooad.portal.application.accountmanagement.dto.AuthResult;
import com.ooad.portal.application.accountmanagement.dto.AuthenticatedUserResponse;
import com.ooad.portal.application.accountmanagement.dto.EnterpriseProfileResponse;
import com.ooad.portal.application.accountmanagement.dto.EnterpriseRegisterRequest;
import com.ooad.portal.application.accountmanagement.dto.EnterpriseVerificationRequest;
import com.ooad.portal.application.accountmanagement.dto.LoginRequest;
import com.ooad.portal.application.accountmanagement.dto.PermissionResponse;
import com.ooad.portal.application.accountmanagement.dto.RoleWithPermissionsResponse;
import com.ooad.portal.application.accountmanagement.dto.UpdateRolePermissionsRequest;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.JwtTokenService;
import com.ooad.portal.common.security.TokenRevocationStore;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.EnterpriseRepository;
import com.ooad.portal.persistence.repository.FileMetadataRepository;
import com.ooad.portal.persistence.repository.PermissionRepository;
import com.ooad.portal.persistence.repository.RoleRepository;
import com.ooad.portal.persistence.repository.UserRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Subsystem proxy implementing {@link IAuthentication} and
 * {@link IAccountAdministration} for {@code Application.AccountManagement} ([7]
 * §2.1, [8] §2.3.1, P0-03, UC02, UC04, UC06).
 *
 * @author @Sonsiunhan
 */
@Service
public class AccountManagementProxy implements IAuthentication, IAccountAdministration {

	private static final String BEARER_PREFIX = "Bearer ";
	private static final String INVALID_CREDENTIALS_MSG = "Email hoặc mật khẩu không chính xác";
	private static final String ADMIN_ROLE_CODE = "ADMIN";
	private static final String ENTERPRISE_ROLE_CODE = "ENTERPRISE";
	static final Set<String> PROTECTED_ADMIN_PERMISSIONS = Set.of("RBAC_MANAGE", "USER_MANAGE", "PROFILE_MANAGE");

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PermissionRepository permissionRepository;
	private final EnterpriseRepository enterpriseRepository;
	private final FileMetadataRepository fileMetadataRepository;
	private final INotificationService notificationService;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenService jwtTokenService;
	private final TokenRevocationStore revocationStore;

	public AccountManagementProxy(UserRepository userRepository, RoleRepository roleRepository,
			PermissionRepository permissionRepository, EnterpriseRepository enterpriseRepository,
			FileMetadataRepository fileMetadataRepository, INotificationService notificationService,
			PasswordEncoder passwordEncoder, JwtTokenService jwtTokenService, TokenRevocationStore revocationStore) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.permissionRepository = permissionRepository;
		this.enterpriseRepository = enterpriseRepository;
		this.fileMetadataRepository = fileMetadataRepository;
		this.notificationService = notificationService;
		this.passwordEncoder = passwordEncoder;
		this.jwtTokenService = jwtTokenService;
		this.revocationStore = revocationStore;
	}

	/**
	 * Authenticates a user, enforces 5-failure 15-minute lockout policy, and issues
	 * a signed JWT access token (UC01, P1-04).
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional(noRollbackFor = BusinessException.class)
	public AuthResult login(LoginRequest request) {
		User user = userRepository.findByEmailIgnoreCase(request.email().trim())
				.orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, INVALID_CREDENTIALS_MSG));

		Instant now = Instant.now();
		if (user.getStatus() == AccountStatus.PENDING_VERIFICATION) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Tài khoản đang chờ Quản trị viên xác minh");
		}
		if (user.isLocked(now)) {
			throw new BusinessException(ErrorCode.ACCOUNT_LOCKED, "Tài khoản đang tạm khóa. Vui lòng thử lại sau");
		}

		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			user.recordFailedLogin(now);
			userRepository.save(user);
			if (user.isLocked(now)) {
				throw new BusinessException(ErrorCode.ACCOUNT_LOCKED,
						"Đăng nhập sai 5 lần liên tiếp. Tài khoản bị khóa tạm 15 phút");
			}
			throw new BusinessException(ErrorCode.UNAUTHORIZED, INVALID_CREDENTIALS_MSG);
		}

		user.resetFailedLogins(now);
		userRepository.save(user);

		Role role = loadRoleWithPermissions(user);
		List<String> permissions = extractPermissionCodes(role);
		String accessToken = jwtTokenService.generateAccessToken(user.getId(), user.getEmail(), role.getCode(), now);

		return new AuthResult(accessToken, "Bearer", jwtTokenService.getExpirationSeconds(),
				toUserResponse(user, role.getCode(), permissions));
	}

	/**
	 * Revokes the caller's Bearer token so it cannot be reused after logout.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	public void logout(String authorizationHeader) {
		if (authorizationHeader == null || !authorizationHeader.startsWith(BEARER_PREFIX)) {
			return;
		}
		String rawToken = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
		jwtTokenService.parseToken(rawToken)
				.ifPresent(parsed -> revocationStore.revoke(parsed.jti(), parsed.expiresAt()));
	}

	@Override
	@Transactional(readOnly = true)
	public AuthenticatedUserResponse getCurrentUser(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản người dùng"));
		Role role = loadRoleWithPermissions(user);
		return toUserResponse(user, role.getCode(), extractPermissionCodes(role));
	}

	@Override
	@Transactional(readOnly = true)
	public List<RoleWithPermissionsResponse> getAllRolesWithPermissions() {
		return roleRepository.findAllByOrderByIdAsc().stream().map(RoleWithPermissionsResponse::from).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<PermissionResponse> getAllPermissions() {
		return permissionRepository.findAllByOrderByModuleAscCodeAsc().stream().map(PermissionResponse::from).toList();
	}

	/**
	 * Replaces the permission set assigned to a role while preventing removal of
	 * minimum administrative permissions from {@code ADMIN} (UC06).
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional
	public RoleWithPermissionsResponse updateRolePermissions(Long roleId, UpdateRolePermissionsRequest request) {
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

	/**
	 * Registers a new enterprise account in {@code PENDING_VERIFICATION} state,
	 * validates uniqueness of email/tax code and legal proof file purpose, and
	 * notifies active administrators via Kafka (UC02).
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional
	public EnterpriseProfileResponse registerEnterprise(EnterpriseRegisterRequest request) {
		String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
		String normalizedTaxCode = request.taxCode().trim();

		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new BusinessException(ErrorCode.CONFLICT, "Email đã được đăng ký trong hệ thống");
		}
		if (enterpriseRepository.existsByTaxCode(normalizedTaxCode)) {
			throw new BusinessException(ErrorCode.CONFLICT, "Mã số thuế đã được đăng ký trong hệ thống");
		}

		FileMetadata proofFile = fileMetadataRepository.findById(request.proofFileId())
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tệp minh chứng pháp lý"));
		if (proofFile.getFilePurpose() != FilePurpose.ENTERPRISE_PROOF) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Tệp đính kèm không thuộc loại minh chứng doanh nghiệp hợp lệ");
		}

		Role enterpriseRole = roleRepository.findByCode(ENTERPRISE_ROLE_CODE).orElseThrow(
				() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "Không tìm thấy vai trò Doanh nghiệp"));

		User user = new User(normalizedEmail, passwordEncoder.encode(request.password()), request.fullName().trim(),
				trimToNull(request.phone()), AccountStatus.PENDING_VERIFICATION, enterpriseRole);
		User savedUser = userRepository.save(user);

		Enterprise enterprise = new Enterprise(savedUser, request.companyName().trim(), normalizedTaxCode,
				request.representativeName().trim(), trimToNull(request.website()), trimToNull(request.description()),
				proofFile);
		Enterprise savedEnterprise = enterpriseRepository.save(enterprise);

		notifyAdminsOfNewEnterprise(savedEnterprise);
		return EnterpriseProfileResponse.from(savedEnterprise);
	}

	@Override
	@Transactional(readOnly = true)
	public PageResponse<EnterpriseProfileResponse> listEnterprises(EnterpriseVerificationStatus status, String keyword,
			Pageable pageable) {
		String cleanKeyword = trimToNull(keyword);
		Page<EnterpriseProfileResponse> page = enterpriseRepository.searchEnterprises(status, cleanKeyword, pageable)
				.map(EnterpriseProfileResponse::from);
		return PageResponse.from(page);
	}

	@Override
	@Transactional(readOnly = true)
	public EnterpriseProfileResponse getEnterpriseDetail(Long enterpriseUserId) {
		Enterprise enterprise = enterpriseRepository.findDetailByUserId(enterpriseUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy hồ sơ doanh nghiệp"));
		return EnterpriseProfileResponse.from(enterprise);
	}

	/**
	 * Applies an administrative verification decision, synchronizes the linked
	 * {@link User} status, and dispatches a Kafka notification to the enterprise
	 * (UC04).
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional
	public EnterpriseProfileResponse verifyEnterprise(Long enterpriseUserId, EnterpriseVerificationRequest request,
			Long adminUserId) {
		Enterprise enterprise = enterpriseRepository.findDetailByUserId(enterpriseUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy hồ sơ doanh nghiệp"));

		if (enterprise.getVerificationStatus() == EnterpriseVerificationStatus.VERIFIED
				|| enterprise.getVerificationStatus() == EnterpriseVerificationStatus.REJECTED) {
			throw new BusinessException(ErrorCode.CONFLICT, "Hồ sơ doanh nghiệp đã được xử lý quyết định cuối cùng");
		}

		EnterpriseVerificationStatus decision = request.decision();
		if (decision == EnterpriseVerificationStatus.PENDING_VERIFICATION) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Quyết định xác minh không hợp lệ");
		}

		String cleanNote = trimToNull(request.note());
		if ((decision == EnterpriseVerificationStatus.NEED_MORE_INFO
				|| decision == EnterpriseVerificationStatus.REJECTED) && cleanNote == null) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Vui lòng nhập ghi chú lý do khi yêu cầu bổ sung hoặc từ chối hồ sơ");
		}

		User adminUser = userRepository.findById(adminUserId).orElseThrow(
				() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản quản trị viên"));

		enterprise.applyVerificationDecision(decision, cleanNote, adminUser, Instant.now());
		User enterpriseUser = enterprise.getUser();
		enterpriseUser.changeStatus(mapAccountStatus(decision));

		userRepository.save(enterpriseUser);
		Enterprise saved = enterpriseRepository.save(enterprise);

		notifyEnterpriseOfVerificationDecision(saved, decision, cleanNote);
		return EnterpriseProfileResponse.from(saved);
	}

	private void notifyAdminsOfNewEnterprise(Enterprise enterprise) {
		List<User> activeAdmins = userRepository.findByRole_CodeAndStatus(ADMIN_ROLE_CODE, AccountStatus.ACTIVE);
		if (activeAdmins.isEmpty()) {
			return;
		}
		String title = "Hồ sơ doanh nghiệp mới chờ xác minh: " + enterprise.getCompanyName();
		String content = "Doanh nghiệp " + enterprise.getCompanyName() + " (MST: " + enterprise.getTaxCode()
				+ ") vừa đăng ký tài khoản và tải minh chứng pháp lý. Vui lòng kiểm tra và phê duyệt.";
		List<NotificationCommand> commands = activeAdmins.stream()
				.map(admin -> new NotificationCommand(admin.getId(), admin.getEmail(),
						NotificationEventType.ENTERPRISE_REGISTERED, NotificationChannel.BOTH, title, content,
						"ENTERPRISE", enterprise.getUserId()))
				.toList();
		notificationService.sendBatch(commands);
	}

	private void notifyEnterpriseOfVerificationDecision(Enterprise enterprise, EnterpriseVerificationStatus decision,
			String note) {
		String decisionLabel = switch (decision) {
			case VERIFIED -> "đã được phê duyệt";
			case NEED_MORE_INFO -> "cần bổ sung thêm minh chứng";
			case REJECTED -> "đã bị từ chối";
			case PENDING_VERIFICATION -> "đang chờ xác minh";
		};
		String title = "Kết quả xác minh tài khoản doanh nghiệp: " + enterprise.getCompanyName();
		String content = "Hồ sơ doanh nghiệp " + enterprise.getCompanyName() + " " + decisionLabel + "."
				+ (note != null ? " Ghi chú từ Quản trị viên: " + note : "");
		User enterpriseUser = enterprise.getUser();
		notificationService.send(new NotificationCommand(enterpriseUser.getId(), enterpriseUser.getEmail(),
				NotificationEventType.ENTERPRISE_VERIFICATION_DECIDED, NotificationChannel.BOTH, title, content,
				"ENTERPRISE", enterprise.getUserId()));
	}

	private AccountStatus mapAccountStatus(EnterpriseVerificationStatus decision) {
		return switch (decision) {
			case VERIFIED -> AccountStatus.ACTIVE;
			case NEED_MORE_INFO, PENDING_VERIFICATION -> AccountStatus.PENDING_VERIFICATION;
			case REJECTED -> AccountStatus.LOCKED;
		};
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private Role loadRoleWithPermissions(User user) {
		Long roleId = user.getRole().getId();
		if (roleId == null) {
			return user.getRole();
		}
		return roleRepository.findWithPermissionsById(roleId).orElse(user.getRole());
	}

	private List<String> extractPermissionCodes(Role role) {
		return role.getPermissions().stream().map(Permission::getCode).sorted().toList();
	}

	private AuthenticatedUserResponse toUserResponse(User user, String roleCode, List<String> permissions) {
		return new AuthenticatedUserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
				roleCode, user.getStatus(), permissions);
	}
}
