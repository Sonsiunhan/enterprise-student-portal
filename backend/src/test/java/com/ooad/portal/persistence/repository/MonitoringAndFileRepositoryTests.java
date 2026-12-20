package com.ooad.portal.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.systemmonitoring.AuditLog;
import com.ooad.portal.domain.systemmonitoring.IncidentRecord;
import com.ooad.portal.domain.systemmonitoring.IncidentSeverity;
import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import com.ooad.portal.persistence.config.JpaAuditingConfig;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.IncidentRecordRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Slice tests verifying {@code Domain.SystemMonitoring} and
 * {@code Services.FileStorage} entities and repositories.
 *
 * @author @Sonsiunhan
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class MonitoringAndFileRepositoryTests {

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private EnterpriseRepository enterpriseRepository;

	@Autowired
	private FileMetadataRepository fileMetadataRepository;

	@Autowired
	private AuditLogRepository auditLogRepository;

	@Autowired
	private IncidentRecordRepository incidentRecordRepository;

	@Test
	void savesFileMetadataAndLinksEnterpriseProofFile() {
		Role enterpriseRole = findOrCreateRole("ENTERPRISE", "Enterprise");
		Role adminRole = findOrCreateRole("ADMIN", "Admin");

		User enterpriseUser = userRepository.saveAndFlush(new User("partner@tech.vn", "hash", "Tech Partner",
				"0909999999", AccountStatus.PENDING_VERIFICATION, enterpriseRole));
		User adminUser = userRepository.saveAndFlush(
				new User("admin@vnu.edu.vn", "hash", "Admin", "0908888888", AccountStatus.ACTIVE, adminRole));

		FileMetadata proof = fileMetadataRepository.saveAndFlush(
				new FileMetadata("enterprise-proof/2026/license-001.pdf", "portal-files", "business-license.pdf",
						"application/pdf", 102400L, "a".repeat(64), FilePurpose.ENTERPRISE_PROOF, enterpriseUser));

		Enterprise enterprise = enterpriseRepository.saveAndFlush(new Enterprise(enterpriseUser, "Tech JSC",
				"0109876543", "Pham Van D", "https://tech.vn", "AI solutions", proof));

		Instant verifiedAt = Instant.parse("2026-12-19T12:00:00Z");
		enterprise.applyVerificationDecision(EnterpriseVerificationStatus.VERIFIED, "Valid business license", adminUser,
				verifiedAt);
		enterpriseRepository.saveAndFlush(enterprise);

		assertThat(fileMetadataRepository.findByObjectKey("enterprise-proof/2026/license-001.pdf")).isPresent();
		assertThat(fileMetadataRepository.findByUploadedById(enterpriseUser.getId())).hasSize(1);

		Enterprise loaded = enterpriseRepository.findByTaxCode("0109876543").orElseThrow();
		assertThat(loaded.getProofFile().getSha256Hash()).isEqualTo("a".repeat(64));
		assertThat(loaded.getVerificationStatus()).isEqualTo(EnterpriseVerificationStatus.VERIFIED);
		assertThat(loaded.getVerifiedAt()).isEqualTo(verifiedAt);
	}

	@Test
	void savesAppendOnlyAuditLogAndTracksIncidentRecord() {
		Role adminRole = findOrCreateRole("ADMIN", "Admin");
		User admin = userRepository.saveAndFlush(
				new User("sec@vnu.edu.vn", "hash", "Security Admin", null, AccountStatus.ACTIVE, adminRole));

		Instant eventTime = Instant.parse("2026-12-19T11:30:00Z");
		AuditLog auditLog = auditLogRepository.saveAndFlush(new AuditLog(eventTime, admin, "AUTH_LOGIN_FAILED", "USER",
				String.valueOf(admin.getId()), "192.168.1.10", 423, "ACCOUNT_LOCKED", "5 consecutive failed logins"));

		assertThat(auditLog.getId()).isNotNull();
		assertThat(auditLogRepository.findByActionAndTimestampBetween("AUTH_LOGIN_FAILED", eventTime.minusSeconds(60),
				eventTime.plusSeconds(60), PageRequest.of(0, 10)).getTotalElements()).isEqualTo(1);
		assertThat(auditLogRepository.findByActorId(admin.getId(), PageRequest.of(0, 10)).getTotalElements())
				.isEqualTo(1);

		IncidentRecord incident = incidentRecordRepository.saveAndFlush(new IncidentRecord("Repeated login lockouts",
				"Brute force pattern detected", IncidentSeverity.HIGH, auditLog, admin));
		assertThat(incident.getStatus()).isEqualTo(IncidentStatus.OPEN);

		Instant resolvedAt = Instant.parse("2026-12-19T12:15:00Z");
		incident.updateStatus(IncidentStatus.RESOLVED, "Blocked offending IP range", resolvedAt);
		incidentRecordRepository.saveAndFlush(incident);

		assertThat(incidentRecordRepository.findByStatus(IncidentStatus.RESOLVED, PageRequest.of(0, 10))
				.getTotalElements()).isEqualTo(1);
		assertThat(incident.getResolvedAt()).isEqualTo(resolvedAt);
	}

	private Role findOrCreateRole(String code, String name) {
		return roleRepository.findByCode(code).orElseGet(() -> roleRepository.saveAndFlush(new Role(code, name, name)));
	}
}
