package com.ooad.portal.application.courseprojectdelivery.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignTaskRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignmentMilestoneItemRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateAssignmentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests for {@link TaskAssignmentService} covering milestone cloning,
 * ownership guards, group-lock rules, submission-protected cancellation, and
 * Kafka notifications (SON-10, UC13).
 *
 * @author @Sonsiunhan
 */
class TaskAssignmentServiceTests {

	private CourseClassRepository courseClassRepository;
	private RequirementReceptionRepository receptionRepository;
	private MilestoneRepository milestoneRepository;
	private AssignmentRepository assignmentRepository;
	private AssignmentMilestoneRepository assignmentMilestoneRepository;
	private SubmissionRepository submissionRepository;
	private INotificationService notificationService;

	private TaskAssignmentService service;

	private Lecturer lecturer;
	private CourseClass courseClass;
	private Requirement requirement;
	private RequirementReception reception;
	private Milestone sourceM1;
	private Milestone sourceM2;

	@BeforeEach
	void setUp() {
		courseClassRepository = mock(CourseClassRepository.class);
		receptionRepository = mock(RequirementReceptionRepository.class);
		milestoneRepository = mock(MilestoneRepository.class);
		assignmentRepository = mock(AssignmentRepository.class);
		assignmentMilestoneRepository = mock(AssignmentMilestoneRepository.class);
		submissionRepository = mock(SubmissionRepository.class);
		notificationService = mock(INotificationService.class);

		service = new TaskAssignmentService(courseClassRepository, receptionRepository, milestoneRepository,
				assignmentRepository, assignmentMilestoneRepository, submissionRepository, notificationService);

		Role lecturerRole = new Role("LECTURER", "Giảng viên", null);
		User lecturerUser = new User("lecturer@portal.local", "hash", "TS. Nguyễn Văn A", "0901234567",
				AccountStatus.ACTIVE, lecturerRole);
		ReflectionTestUtils.setField(lecturerUser, "id", 10L);
		lecturer = new Lecturer(lecturerUser, "GV010", "CNTT", "TS");
		ReflectionTestUtils.setField(lecturer, "userId", 10L);

		Role studentRole = new Role("STUDENT", "Sinh viên", null);
		User studentUser1 = new User("sv1@portal.local", "hash", "Sinh viên 1", null, AccountStatus.ACTIVE,
				studentRole);
		ReflectionTestUtils.setField(studentUser1, "id", 101L);
		Student student1 = new Student(studentUser1, "20220001", "KHMT", "K67");
		ReflectionTestUtils.setField(student1, "userId", 101L);

		User studentUser2 = new User("sv2@portal.local", "hash", "Sinh viên 2", null, AccountStatus.ACTIVE,
				studentRole);
		ReflectionTestUtils.setField(studentUser2, "id", 102L);
		Student student2 = new Student(studentUser2, "20220002", "KHMT", "K67");
		ReflectionTestUtils.setField(student2, "userId", 102L);

		courseClass = new CourseClass("IT3100-01", "IT3100", "Phân tích thiết kế hướng đối tượng", "20252", lecturer,
				"EXT-01");
		ReflectionTestUtils.setField(courseClass, "id", 20L);
		courseClass.enrollStudent(student1);
		courseClass.enrollStudent(student2);

		Role entRole = new Role("ENTERPRISE", "Doanh nghiệp", null);
		User entUser = new User("ent@corp.vn", "hash", "Công ty ABC", null, AccountStatus.ACTIVE, entRole);
		ReflectionTestUtils.setField(entUser, "id", 30L);
		Enterprise enterprise = new Enterprise(entUser, "Công ty ABC", "0101234567", "Đại diện ABC", null, null, null);
		ReflectionTestUtils.setField(enterprise, "userId", 30L);

		requirement = new Requirement(enterprise, "Hệ thống quản lý kho", "Mô tả", "Mục tiêu", "Java/Spring", "ERP",
				RequirementStatus.PUBLISHED, Instant.now().plusSeconds(86400 * 10),
				Instant.now().plusSeconds(86400 * 60));
		ReflectionTestUtils.setField(requirement, "id", 40L);

		reception = new RequirementReception(requirement, lecturer, Instant.now(), "Nhận dạy kỳ 20252");
		ReflectionTestUtils.setField(reception, "id", 50L);

		sourceM1 = new Milestone(requirement, "Mốc 1: Phân tích", "SRS + UML", 1, 14);
		ReflectionTestUtils.setField(sourceM1, "id", 61L);
		sourceM2 = new Milestone(requirement, "Mốc 2: Triển khai", "Source + Demo", 2, 42);
		ReflectionTestUtils.setField(sourceM2, "id", 62L);
	}

	@Test
	void assignTaskClonesSourceMilestonesAndNotifiesEnrolledStudents() {
		when(courseClassRepository.findWithStudentsById(20L)).thenReturn(Optional.of(courseClass));
		when(receptionRepository.findWithDetailsById(50L)).thenReturn(Optional.of(reception));
		when(assignmentRepository.existsByCourseClassIdAndReceptionIdAndStatus(20L, 50L, AssignmentStatus.ACTIVE))
				.thenReturn(false);
		when(milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(40L)).thenReturn(List.of(sourceM1, sourceM2));
		when(assignmentRepository.save(any(Assignment.class))).thenAnswer(inv -> {
			Assignment saved = inv.getArgument(0);
			ReflectionTestUtils.setField(saved, "id", 70L);
			return saved;
		});
		when(assignmentMilestoneRepository.saveAll(anyList())).thenAnswer(inv -> {
			List<AssignmentMilestone> list = inv.getArgument(0);
			long seq = 700L;
			for (AssignmentMilestone m : list) {
				ReflectionTestUtils.setField(m, "id", ++seq);
			}
			return list;
		});

		AssignmentResponse response = service.assignTask(10L,
				new AssignTaskRequest(20L, 50L, "Đồ án quản lý kho IT3100-01", "Nộp đúng hạn", 3, 5, 3, null));

		assertThat(response.id()).isEqualTo(70L);
		assertThat(response.status()).isEqualTo(AssignmentStatus.ACTIVE);
		assertThat(response.milestones()).hasSize(2);
		assertThat(response.milestones().get(0).sourceMilestoneId()).isEqualTo(61L);
		assertThat(response.milestones().get(0).title()).isEqualTo("Mốc 1: Phân tích");
		assertThat(response.milestones().get(1).sourceMilestoneId()).isEqualTo(62L);

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<NotificationCommand>> captor = ArgumentCaptor.forClass(List.class);
		verify(notificationService).sendBatch(captor.capture());
		assertThat(captor.getValue()).hasSize(2).allMatch(cmd -> cmd.eventType() == NotificationEventType.TASK_ASSIGNED
				&& "ASSIGNMENT".equals(cmd.referenceType()) && Long.valueOf(70L).equals(cmd.referenceId()));
	}

	@Test
	void assignTaskRejectsClassOwnedByAnotherLecturer() {
		when(courseClassRepository.findWithStudentsById(20L)).thenReturn(Optional.of(courseClass));

		assertThatThrownBy(
				() -> service.assignTask(999L, new AssignTaskRequest(20L, 50L, "Bài tập", null, 2, 4, 3, null)))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.FORBIDDEN);
	}

	@Test
	void assignTaskRejectsDuplicateActiveAssignmentOnSameClass() {
		when(courseClassRepository.findWithStudentsById(20L)).thenReturn(Optional.of(courseClass));
		when(receptionRepository.findWithDetailsById(50L)).thenReturn(Optional.of(reception));
		when(assignmentRepository.existsByCourseClassIdAndReceptionIdAndStatus(20L, 50L, AssignmentStatus.ACTIVE))
				.thenReturn(true);

		assertThatThrownBy(
				() -> service.assignTask(10L, new AssignTaskRequest(20L, 50L, "Bài tập trùng", null, 2, 4, 3, null)))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.CONFLICT);
	}

	@Test
	void assignTaskWithCustomMilestonesRejectsDuplicateOrderIndex() {
		when(courseClassRepository.findWithStudentsById(20L)).thenReturn(Optional.of(courseClass));
		when(receptionRepository.findWithDetailsById(50L)).thenReturn(Optional.of(reception));
		when(assignmentRepository.existsByCourseClassIdAndReceptionIdAndStatus(20L, 50L, AssignmentStatus.ACTIVE))
				.thenReturn(false);
		when(milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(40L)).thenReturn(List.of(sourceM1, sourceM2));
		when(assignmentRepository.save(any(Assignment.class))).thenAnswer(inv -> inv.getArgument(0));

		Instant due = Instant.now().plusSeconds(86400 * 7);
		List<AssignmentMilestoneItemRequest> dupes = List.of(
				new AssignmentMilestoneItemRequest(61L, "Mốc A", null, 1, due, 2),
				new AssignmentMilestoneItemRequest(62L, "Mốc B", null, 1, due, 2));

		assertThatThrownBy(
				() -> service.assignTask(10L, new AssignTaskRequest(20L, 50L, "Bài tập", null, 2, 4, 3, dupes)))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void updateAssignmentUpdatesClassMilestonesWithoutAlteringSourceMilestone() {
		Assignment existing = new Assignment(courseClass, reception, "Tiêu đề cũ", "HD cũ", 3, 5, 3);
		ReflectionTestUtils.setField(existing, "id", 70L);
		AssignmentMilestone cm1 = new AssignmentMilestone(existing, sourceM1, "Mốc 1: Phân tích", "SRS + UML", 1,
				Instant.now().plusSeconds(86400 * 10), 3);
		ReflectionTestUtils.setField(cm1, "id", 701L);

		when(assignmentRepository.findWithDetailsById(70L)).thenReturn(Optional.of(existing));
		when(assignmentRepository.save(any(Assignment.class))).thenAnswer(inv -> inv.getArgument(0));
		when(submissionRepository.existsByAssignmentMilestoneAssignmentId(70L)).thenReturn(false);
		when(assignmentMilestoneRepository.findByAssignmentIdOrderByOrderIndexAsc(70L)).thenReturn(List.of(cm1));
		when(milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(40L)).thenReturn(List.of(sourceM1, sourceM2));
		when(assignmentMilestoneRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

		Instant newDue = Instant.now().plusSeconds(86400 * 21);
		AssignmentResponse updated = service.updateAssignment(10L, 70L,
				new UpdateAssignmentRequest("Tiêu đề mới", "HD mới", 2, 4, 5,
						List.of(new AssignmentMilestoneItemRequest(61L, "Mốc 1 (Tùy chỉnh lớp)", "Báo cáo mới", 1,
								newDue, 5))));

		assertThat(updated.title()).isEqualTo("Tiêu đề mới");
		assertThat(updated.minGroupSize()).isEqualTo(2);
		assertThat(updated.maxGroupSize()).isEqualTo(4);
		assertThat(updated.milestones().get(0).title()).isEqualTo("Mốc 1 (Tùy chỉnh lớp)");
		assertThat(updated.milestones().get(0).maxSubmissions()).isEqualTo(5);
		// Verify source enterprise milestone was NOT mutated
		assertThat(sourceM1.getTitle()).isEqualTo("Mốc 1: Phân tích");
		assertThat(sourceM1.getDeliverableDescription()).isEqualTo("SRS + UML");
	}

	@Test
	void cancelAssignmentSucceedsWhenNoSubmissionsExistAndNotifiesStudents() {
		Assignment existing = new Assignment(courseClass, reception, "Bài tập hủy", null, 3, 5, 3);
		ReflectionTestUtils.setField(existing, "id", 70L);

		when(assignmentRepository.findWithDetailsById(70L)).thenReturn(Optional.of(existing));
		when(submissionRepository.existsByAssignmentMilestoneAssignmentId(70L)).thenReturn(false);
		when(assignmentRepository.save(any(Assignment.class))).thenAnswer(inv -> inv.getArgument(0));
		when(assignmentMilestoneRepository.findByAssignmentIdOrderByOrderIndexAsc(70L)).thenReturn(List.of());

		AssignmentResponse cancelled = service.cancelAssignment(10L, 70L);

		assertThat(cancelled.status()).isEqualTo(AssignmentStatus.CANCELLED);
		verify(notificationService).sendBatch(anyList());
	}

	@Test
	void cancelAssignmentRejectedWithConflictWhenSubmissionsExist() {
		Assignment existing = new Assignment(courseClass, reception, "Bài tập đã nộp", null, 3, 5, 3);
		ReflectionTestUtils.setField(existing, "id", 70L);

		when(assignmentRepository.findWithDetailsById(70L)).thenReturn(Optional.of(existing));
		when(submissionRepository.existsByAssignmentMilestoneAssignmentId(70L)).thenReturn(true);

		assertThatThrownBy(() -> service.cancelAssignment(10L, 70L)).isInstanceOf(BusinessException.class)
				.extracting(ex -> ((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
		verify(assignmentRepository, never()).save(any());
		verify(notificationService, never()).sendBatch(anyList());
	}
}
