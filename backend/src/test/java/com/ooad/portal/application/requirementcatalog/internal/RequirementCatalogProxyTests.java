package com.ooad.portal.application.requirementcatalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.requirementcatalog.dto.request.CreateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.MilestoneItemRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.UpdateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.UpdateRequirementStatusRequest;
import com.ooad.portal.application.requirementcatalog.dto.response.EnterpriseRequirementResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.services.notification.INotificationService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests verifying {@link EnterpriseRequirementService} UC09 requirement
 * creation, lifecycle transitions, reception-based deletion guards, and Kafka
 * lecturer notifications.
 *
 * @author Hieu
 */
@ExtendWith(MockitoExtension.class)
class RequirementCatalogProxyTests {

	@Mock
	private RequirementRepository requirementRepository;

	@Mock
	private MilestoneRepository milestoneRepository;

	@Mock
	private RequirementReceptionRepository receptionRepository;

	@Mock
	private EnterpriseRepository enterpriseRepository;

	@Mock
	private INotificationService notificationService;

	private EnterpriseRequirementService service;

	@BeforeEach
	void setUp() {
		service = new EnterpriseRequirementService(requirementRepository, milestoneRepository, receptionRepository,
				enterpriseRepository, notificationService);
	}

	@Test
	void createRequirementRequiresVerifiedEnterpriseAndUniqueMilestoneOrder() {
		User entUser = new User("ent@portal.local", "hash", "Ent", null, AccountStatus.ACTIVE,
				new Role("ENTERPRISE", "DN", null));
		ReflectionTestUtils.setField(entUser, "id", 2L);
		Enterprise unverified = new Enterprise(entUser, "ACME", "0100000099", "Rep", null, null, null);
		ReflectionTestUtils.setField(unverified, "userId", 2L);

		CreateRequirementRequest req = new CreateRequirementRequest("Hệ thống ERP", "Mục tiêu", "Mô tả bài toán",
				"Fintech", "Java, React", RequirementStatus.DRAFT, null, null,
				List.of(new MilestoneItemRequest("Mốc 1", "SRS", 1, 14)));

		when(enterpriseRepository.findById(2L)).thenReturn(Optional.of(unverified));
		assertThatThrownBy(() -> service.createRequirement(2L, req)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.FORBIDDEN);

		unverified.applyVerificationDecision(EnterpriseVerificationStatus.VERIFIED, "OK", entUser, Instant.now());
		CreateRequirementRequest dupOrderReq = new CreateRequirementRequest("Hệ thống ERP", "Mục tiêu", "Mô tả",
				"Fintech", "Java", RequirementStatus.DRAFT, null, null,
				List.of(new MilestoneItemRequest("Mốc 1", "SRS", 1, 14),
						new MilestoneItemRequest("Mốc 2", "Design", 1, 28)));
		assertThatThrownBy(() -> service.createRequirement(2L, dupOrderReq)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void updateAndStatusTransitionEnforceLifecycleAndNotifyReceivingLecturers() {
		Enterprise enterprise = buildVerifiedEnterprise(2L, "ACME Corp");
		Requirement requirement = new Requirement(enterprise, "Đề tài AI", "Mục tiêu", "Mô tả", "AI", "Python",
				RequirementStatus.DRAFT, null, null);
		ReflectionTestUtils.setField(requirement, "id", 10L);
		Milestone m1 = new Milestone(requirement, "Mốc 1", "Báo cáo", 1, 14);

		when(requirementRepository.findWithEnterpriseById(10L)).thenReturn(Optional.of(requirement));
		when(milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(10L)).thenReturn(List.of(m1));
		when(requirementRepository.save(any(Requirement.class))).thenAnswer(inv -> inv.getArgument(0));

		// Cannot jump directly from DRAFT to CLOSED
		assertThatThrownBy(() -> service.changeRequirementStatus(2L, 10L,
				new UpdateRequirementStatusRequest(RequirementStatus.CLOSED))).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);

		// DRAFT -> PUBLISHED succeeds
		when(receptionRepository.findWithLecturerByRequirementId(10L)).thenReturn(List.of());
		EnterpriseRequirementResponse published = service.changeRequirementStatus(2L, 10L,
				new UpdateRequirementStatusRequest(RequirementStatus.PUBLISHED));
		assertThat(published.status()).isEqualTo(RequirementStatus.PUBLISHED);

		// Updating a requirement that already has a lecturer reception dispatches
		// notification
		User lecturerUser = new User("lecturer@portal.local", "hash", "GV", null, AccountStatus.ACTIVE,
				new Role("LECTURER", "GV", null));
		ReflectionTestUtils.setField(lecturerUser, "id", 3L);
		Lecturer lecturer = new Lecturer(lecturerUser, "GV001", "CNTT", "TS.");
		RequirementReception reception = new RequirementReception(requirement, lecturer, Instant.now(), null);
		when(receptionRepository.findWithLecturerByRequirementId(10L)).thenReturn(List.of(reception));
		when(milestoneRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

		EnterpriseRequirementResponse updated = service.updateRequirement(2L, 10L,
				new UpdateRequirementRequest("Đề tài AI v2", "Mục tiêu mới", "Mô tả mới", "AI", "Python, PyTorch", null,
						null, List.of(new MilestoneItemRequest("Mốc 1 mới", "Prototype", 1, 21))));
		assertThat(updated.title()).isEqualTo("Đề tài AI v2");
		assertThat(updated.hasReceptions()).isTrue();
		verify(notificationService).sendBatch(anyList());

		// PUBLISHED -> CLOSED succeeds and cannot go back to PUBLISHED
		EnterpriseRequirementResponse closed = service.changeRequirementStatus(2L, 10L,
				new UpdateRequirementStatusRequest(RequirementStatus.CLOSED));
		assertThat(closed.status()).isEqualTo(RequirementStatus.CLOSED);
		assertThatThrownBy(() -> service.changeRequirementStatus(2L, 10L,
				new UpdateRequirementStatusRequest(RequirementStatus.PUBLISHED))).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);
	}

	@Test
	void deleteRequirementBlocksWhenLecturerHasReceivedRequirementAndForbidsOtherEnterprise() {
		Enterprise enterprise = buildVerifiedEnterprise(2L, "ACME Corp");
		Requirement requirement = new Requirement(enterprise, "Đề tài IoT", null, "Mô tả", "IoT", "C++",
				RequirementStatus.PUBLISHED, null, null);
		ReflectionTestUtils.setField(requirement, "id", 20L);

		when(requirementRepository.findWithEnterpriseById(20L)).thenReturn(Optional.of(requirement));

		// Other enterprise userId=99L -> FORBIDDEN
		assertThatThrownBy(() -> service.deleteRequirement(99L, 20L)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.FORBIDDEN);

		// Reception exists -> CONFLICT
		when(receptionRepository.existsByRequirementId(20L)).thenReturn(true);
		assertThatThrownBy(() -> service.deleteRequirement(2L, 20L)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);
		verify(requirementRepository, never()).delete(any(Requirement.class));

		// No reception -> deleted cleanly
		when(receptionRepository.existsByRequirementId(20L)).thenReturn(false);
		when(milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(20L)).thenReturn(List.of());
		service.deleteRequirement(2L, 20L);
		verify(requirementRepository).delete(requirement);
	}

	private Enterprise buildVerifiedEnterprise(Long userId, String companyName) {
		User entUser = new User("ent@portal.local", "hash", "Ent", null, AccountStatus.ACTIVE,
				new Role("ENTERPRISE", "DN", null));
		ReflectionTestUtils.setField(entUser, "id", userId);
		Enterprise enterprise = new Enterprise(entUser, companyName, "0100000001", "Rep", null, null, null);
		ReflectionTestUtils.setField(enterprise, "userId", userId);
		enterprise.applyVerificationDecision(EnterpriseVerificationStatus.VERIFIED, "OK", entUser, Instant.now());
		return enterprise;
	}
}
