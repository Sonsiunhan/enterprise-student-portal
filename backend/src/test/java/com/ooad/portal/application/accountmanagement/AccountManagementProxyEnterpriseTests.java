package com.ooad.portal.application.accountmanagement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.accountmanagement.dto.EnterpriseProfileResponse;
import com.ooad.portal.application.accountmanagement.dto.EnterpriseRegisterRequest;
import com.ooad.portal.application.accountmanagement.dto.EnterpriseVerificationRequest;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.JwtProperties;
import com.ooad.portal.common.security.JwtTokenService;
import com.ooad.portal.common.security.TokenRevocationStore;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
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
import com.ooad.portal.services.notification.NotificationCommand;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Unit tests verifying {@link AccountManagementProxy} UC02 enterprise
 * registration and UC04 administrative verification logic.
 *
 * @author @Sonsiunhan
 */
@ExtendWith(MockitoExtension.class)
class AccountManagementProxyEnterpriseTests {

	@Mock
	private UserRepository userRepository;

	@Mock
	private RoleRepository roleRepository;

	@Mock
	private PermissionRepository permissionRepository;

	@Mock
	private EnterpriseRepository enterpriseRepository;

	@Mock
	private FileMetadataRepository fileMetadataRepository;

	@Mock
	private INotificationService notificationService;

	@Mock
	private PasswordEncoder passwordEncoder;

	private AccountManagementProxy proxy;

	@BeforeEach
	void setUp() {
		JwtTokenService jwtTokenService = new JwtTokenService(
				new JwtProperties("unit-test-secret-key-at-least-32-bytes-long-for-hs256!", 3600_000L, 60L));
		proxy = new AccountManagementProxy(userRepository, roleRepository, permissionRepository, enterpriseRepository,
				fileMetadataRepository, notificationService, passwordEncoder, jwtTokenService,
				new TokenRevocationStore());
	}

	@Test
	void registersEnterprisePendingVerificationAndNotifiesActiveAdmins() {
		FileMetadata proof = new FileMetadata("portal-files", "proofs/license.pdf", "license.pdf", "application/pdf",
				1024L, "a".repeat(64), FilePurpose.ENTERPRISE_PROOF, null);
		Role enterpriseRole = new Role("ENTERPRISE", "Doanh nghiệp", null);
		Role adminRole = new Role("ADMIN", "Admin", null);
		User admin = new User("admin@portal.local", "hash", "Admin", null, AccountStatus.ACTIVE, adminRole);

		when(userRepository.existsByEmailIgnoreCase("corp@acme.vn")).thenReturn(false);
		when(enterpriseRepository.existsByTaxCode("0312345678")).thenReturn(false);
		when(fileMetadataRepository.findById(50L)).thenReturn(Optional.of(proof));
		when(roleRepository.findByCode("ENTERPRISE")).thenReturn(Optional.of(enterpriseRole));
		when(passwordEncoder.encode("Secret@123")).thenReturn("bcrypt-hash");
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(enterpriseRepository.save(any(Enterprise.class))).thenAnswer(inv -> inv.getArgument(0));
		when(userRepository.findByRole_CodeAndStatus("ADMIN", AccountStatus.ACTIVE)).thenReturn(List.of(admin));

		EnterpriseProfileResponse result = proxy.registerEnterprise(
				new EnterpriseRegisterRequest("CORP@acme.vn", "Secret@123", "Trần Văn A", "0909123456", "Công ty ACME",
						"0312345678", "Nguyễn Giám Đốc", "https://acme.vn", "Đối tác phần mềm", 50L));

		assertThat(result.email()).isEqualTo("corp@acme.vn");
		assertThat(result.accountStatus()).isEqualTo(AccountStatus.PENDING_VERIFICATION);
		assertThat(result.verificationStatus()).isEqualTo(EnterpriseVerificationStatus.PENDING_VERIFICATION);
		verify(notificationService).sendBatch(anyList());
	}

	@Test
	void rejectsDuplicateEmailTaxCodeOrWrongProofFilePurpose() {
		EnterpriseRegisterRequest req = new EnterpriseRegisterRequest("dup@acme.vn", "Secret@123", "A", null, "ACME",
				"0312345678", "B", null, null, 50L);

		when(userRepository.existsByEmailIgnoreCase("dup@acme.vn")).thenReturn(true);
		assertThatThrownBy(() -> proxy.registerEnterprise(req)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);

		when(userRepository.existsByEmailIgnoreCase("dup@acme.vn")).thenReturn(false);
		when(enterpriseRepository.existsByTaxCode("0312345678")).thenReturn(true);
		assertThatThrownBy(() -> proxy.registerEnterprise(req)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);

		FileMetadata submissionFile = new FileMetadata("portal-files", "sub/report.pdf", "report.pdf",
				"application/pdf", 1024L, "b".repeat(64), FilePurpose.SUBMISSION, null);
		when(enterpriseRepository.existsByTaxCode("0312345678")).thenReturn(false);
		when(fileMetadataRepository.findById(50L)).thenReturn(Optional.of(submissionFile));
		assertThatThrownBy(() -> proxy.registerEnterprise(req)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void verifyEnterpriseUpdatesStatusesNotifiesEnterpriseAndEnforcesGuards() {
		Role enterpriseRole = new Role("ENTERPRISE", "Doanh nghiệp", null);
		Role adminRole = new Role("ADMIN", "Admin", null);
		User entUser = new User("corp@acme.vn", "hash", "A", null, AccountStatus.PENDING_VERIFICATION, enterpriseRole);
		User admin = new User("admin@portal.local", "hash", "Admin", null, AccountStatus.ACTIVE, adminRole);
		Enterprise enterprise = new Enterprise(entUser, "Công ty ACME", "0312345678", "B", null, null, null);

		when(enterpriseRepository.findDetailByUserId(10L)).thenReturn(Optional.of(enterprise));
		when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(enterpriseRepository.save(any(Enterprise.class))).thenAnswer(inv -> inv.getArgument(0));

		// Missing note for REJECTED -> BAD_REQUEST
		assertThatThrownBy(() -> proxy.verifyEnterprise(10L,
				new EnterpriseVerificationRequest(EnterpriseVerificationStatus.REJECTED, "  "), 1L))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);

		// VERIFIED -> AccountStatus.ACTIVE + notify enterprise
		EnterpriseProfileResponse verified = proxy.verifyEnterprise(10L,
				new EnterpriseVerificationRequest(EnterpriseVerificationStatus.VERIFIED, "Hồ sơ hợp lệ"), 1L);
		assertThat(verified.verificationStatus()).isEqualTo(EnterpriseVerificationStatus.VERIFIED);
		assertThat(verified.accountStatus()).isEqualTo(AccountStatus.ACTIVE);
		verify(notificationService).send(any(NotificationCommand.class));

		// Re-verifying already finalized profile -> CONFLICT
		enterprise.applyVerificationDecision(EnterpriseVerificationStatus.VERIFIED, "Done", admin, Instant.now());
		assertThatThrownBy(() -> proxy.verifyEnterprise(10L,
				new EnterpriseVerificationRequest(EnterpriseVerificationStatus.REJECTED, "Late reject"), 1L))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);
		verify(notificationService, never()).sendBatch(anyList());
	}
}
