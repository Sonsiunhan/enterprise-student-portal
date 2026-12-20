package com.ooad.portal.application.courseprojectdelivery.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.courseprojectdelivery.dto.request.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.RequirementReceptionResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests verifying {@link RequirementReceptionService} UC12 adoption
 * validation (status, registration deadline, per-lecturer uniqueness) and
 * cancellation guards against assigned tasks.
 *
 * @author Hieu
 */
@ExtendWith(MockitoExtension.class)
class SearchAndReceiveRequirementUnitTests {

	@Mock
	private RequirementRepository requirementRepository;

	@Mock
	private RequirementReceptionRepository receptionRepository;

	@Mock
	private LecturerRepository lecturerRepository;

	@Mock
	private AssignmentRepository assignmentRepository;

	private RequirementReceptionService receptionService;

	@BeforeEach
	void setUp() {
		receptionService = new RequirementReceptionService(requirementRepository, receptionRepository,
				lecturerRepository, assignmentRepository);
	}

	@Test
	void receiveRequirementChecksPublishedStatusDeadlineAndPerLecturerUniqueness() {
		Lecturer lecturer1 = buildLecturer(3L, "GV001");
		Lecturer lecturer2 = buildLecturer(4L, "GV002");
		Enterprise enterprise = buildEnterprise(2L);

		Requirement draftReq = new Requirement(enterprise, "Draft", null, "Desc", "AI", "Java", RequirementStatus.DRAFT,
				null, null);
		ReflectionTestUtils.setField(draftReq, "id", 10L);

		when(lecturerRepository.findById(3L)).thenReturn(Optional.of(lecturer1));
		when(requirementRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(draftReq));
		assertThatThrownBy(() -> receptionService.receiveRequirement(10L, 3L, null))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);

		// Expired registration deadline -> CONFLICT
		Requirement expiredReq = new Requirement(enterprise, "Expired", null, "Desc", "AI", "Java",
				RequirementStatus.PUBLISHED, Instant.now().minus(1, ChronoUnit.DAYS), null);
		ReflectionTestUtils.setField(expiredReq, "id", 11L);
		when(requirementRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(expiredReq));
		assertThatThrownBy(() -> receptionService.receiveRequirement(11L, 3L, null))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);

		// Open PUBLISHED requirement -> Lecturer 1 succeeds, duplicate Lecturer 1
		// fails, Lecturer 2 succeeds
		Requirement openReq = new Requirement(enterprise, "Open", null, "Desc", "AI", "Java",
				RequirementStatus.PUBLISHED, Instant.now().plus(7, ChronoUnit.DAYS), null);
		ReflectionTestUtils.setField(openReq, "id", 12L);
		when(requirementRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(openReq));
		when(receptionRepository.existsByRequirementIdAndLecturerUserId(12L, 3L)).thenReturn(false);
		when(receptionRepository.save(any(RequirementReception.class))).thenAnswer(inv -> {
			RequirementReception r = inv.getArgument(0);
			ReflectionTestUtils.setField(r, "id", 100L);
			return r;
		});

		RequirementReceptionResponse r1 = receptionService.receiveRequirement(12L, 3L,
				new ReceiveRequirementRequest("  Áp dụng cho lớp OOAD  "));
		assertThat(r1.receptionId()).isEqualTo(100L);
		assertThat(r1.notes()).isEqualTo("Áp dụng cho lớp OOAD");

		// Duplicate by Lecturer 1 -> CONFLICT
		when(receptionRepository.existsByRequirementIdAndLecturerUserId(12L, 3L)).thenReturn(true);
		assertThatThrownBy(() -> receptionService.receiveRequirement(12L, 3L, null))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);

		// Distinct Lecturer 2 -> allowed!
		when(lecturerRepository.findById(4L)).thenReturn(Optional.of(lecturer2));
		when(receptionRepository.existsByRequirementIdAndLecturerUserId(12L, 4L)).thenReturn(false);
		RequirementReceptionResponse r2 = receptionService.receiveRequirement(12L, 4L, null);
		assertThat(r2.lecturerId()).isEqualTo(4L);
	}

	@Test
	void cancelReceptionBlocksWhenAlreadyAssignedToClassAndDeletesOtherwise() {
		Lecturer lecturer = buildLecturer(3L, "GV001");
		Requirement requirement = new Requirement(buildEnterprise(2L), "Open", null, "Desc", "AI", "Java",
				RequirementStatus.PUBLISHED, null, null);
		RequirementReception reception = new RequirementReception(requirement, lecturer, Instant.now(), null);
		ReflectionTestUtils.setField(reception, "id", 55L);

		when(receptionRepository.findByRequirementIdAndLecturerUserId(12L, 3L)).thenReturn(Optional.of(reception));
		when(assignmentRepository.existsByReceptionId(55L)).thenReturn(true);

		assertThatThrownBy(() -> receptionService.cancelReception(12L, 3L)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.CONFLICT);
		verify(receptionRepository, never()).delete(any());

		when(assignmentRepository.existsByReceptionId(55L)).thenReturn(false);
		receptionService.cancelReception(12L, 3L);
		verify(receptionRepository).delete(reception);
	}

	private Lecturer buildLecturer(Long userId, String code) {
		User user = new User(code + "@portal.local", "hash", "GV", null, AccountStatus.ACTIVE,
				new Role("LECTURER", "GV", null));
		ReflectionTestUtils.setField(user, "id", userId);
		Lecturer lecturer = new Lecturer(user, code, "CNTT", "TS.");
		ReflectionTestUtils.setField(lecturer, "userId", userId);
		return lecturer;
	}

	private Enterprise buildEnterprise(Long userId) {
		User user = new User("ent@portal.local", "hash", "DN", null, AccountStatus.ACTIVE,
				new Role("ENTERPRISE", "DN", null));
		ReflectionTestUtils.setField(user, "id", userId);
		Enterprise enterprise = new Enterprise(user, "ACME", "0100000001", "Rep", null, null, null);
		ReflectionTestUtils.setField(enterprise, "userId", userId);
		return enterprise;
	}
}
