package com.ooad.portal.application.accountmanagement.internal;

import com.ooad.portal.application.accountmanagement.dto.request.EnterpriseRegisterRequest;
import com.ooad.portal.application.accountmanagement.dto.request.EnterpriseVerificationRequest;
import com.ooad.portal.application.accountmanagement.dto.response.EnterpriseProfileResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling enterprise partner registration
 * (UC02) and administrative verification decisions (UC04). External callers
 * MUST go through {@link IAccountAdministration}.
 *
 * @author @Sonsiunhan
 */
@Service
class EnterpriseVerificationService {

	private static final String ADMIN_ROLE_CODE = "ADMIN";
	private static final String ENTERPRISE_ROLE_CODE = "ENTERPRISE";

	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final EnterpriseRepository enterpriseRepository;
	private final FileMetadataRepository fileMetadataRepository;
	private final INotificationService notificationService;
	private final PasswordEncoder passwordEncoder;

	EnterpriseVerificationService(UserRepository userRepository, RoleRepository roleRepository,
			EnterpriseRepository enterpriseRepository, FileMetadataRepository fileMetadataRepository,
			INotificationService notificationService, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.enterpriseRepository = enterpriseRepository;
		this.fileMetadataRepository = fileMetadataRepository;
		this.notificationService = notificationService;
		this.passwordEncoder = passwordEncoder;
	}

	/**
	 * Registers a new enterprise account in {@code PENDING_VERIFICATION} state,
	 * validates uniqueness of email/tax code and legal proof file purpose, and
	 * notifies active administrators via Kafka (UC02).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	EnterpriseProfileResponse registerEnterprise(EnterpriseRegisterRequest request) {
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

	@Transactional(readOnly = true)
	PageResponse<EnterpriseProfileResponse> listEnterprises(EnterpriseVerificationStatus status, String keyword,
			Pageable pageable) {
		String cleanKeyword = trimToNull(keyword);
		Page<EnterpriseProfileResponse> page = enterpriseRepository.searchEnterprises(status, cleanKeyword, pageable)
				.map(EnterpriseProfileResponse::from);
		return PageResponse.from(page);
	}

	@Transactional(readOnly = true)
	EnterpriseProfileResponse getEnterpriseDetail(Long enterpriseUserId) {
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
	@Transactional
	EnterpriseProfileResponse verifyEnterprise(Long enterpriseUserId, EnterpriseVerificationRequest request,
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
}
