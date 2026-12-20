package com.ooad.portal.application.courseprojectdelivery.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.courseprojectdelivery.dto.request.SubmitDeliverableRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateMilestoneProgressRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneProgressResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.SubmissionResponse;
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
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.projectexecution.MilestoneProgress;
import com.ooad.portal.domain.projectexecution.ProgressStatus;
import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.projectexecution.MilestoneProgressRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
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
 * Unit tests for {@link SubmissionProgressService} covering leader-only
 * submissions, idempotency, deadline and quota enforcement, MinIO file checks,
 * progress updates, and Kafka notifications (SON-12, UC17).
 *
 * @author @Sonsiunhan
 */
class SubmissionProgressServiceTests {

	private StudentGroupRepository studentGroupRepository;
	private StudentGroupMemberRepository memberRepository;
	private AssignmentMilestoneRepository assignmentMilestoneRepository;
	private MilestoneProgressRepository progressRepository;
	private SubmissionRepository submissionRepository;
	private FileMetadataRepository fileMetadataRepository;
	private StudentRepository studentRepository;
	private INotificationService notificationService;

	private SubmissionProgressService service;

	private Student leader;
	private Student teammate;
	private StudentGroup group;
	private Assignment assignment;
	private AssignmentMilestone milestone;
	private FileMetadata submissionFile;

	@BeforeEach
	void setUp() {
		studentGroupRepository = mock(StudentGroupRepository.class);
		memberRepository = mock(StudentGroupMemberRepository.class);
		assignmentMilestoneRepository = mock(AssignmentMilestoneRepository.class);
		progressRepository = mock(MilestoneProgressRepository.class);
		submissionRepository = mock(SubmissionRepository.class);
		fileMetadataRepository = mock(FileMetadataRepository.class);
		studentRepository = mock(StudentRepository.class);
		notificationService = mock(INotificationService.class);

		service = new SubmissionProgressService(studentGroupRepository, memberRepository, assignmentMilestoneRepository,
				progressRepository, submissionRepository, fileMetadataRepository, studentRepository,
				notificationService);

		Role lecturerRole = new Role("LECTURER", "Giảng viên", null);
		User lecturerUser = new User("gv@portal.local", "hash", "GV A", null, AccountStatus.ACTIVE, lecturerRole);
		ReflectionTestUtils.setField(lecturerUser, "id", 10L);
		Lecturer lecturer = new Lecturer(lecturerUser, "GV01", "CNTT", "TS");
		ReflectionTestUtils.setField(lecturer, "userId", 10L);

		Role studentRole = new Role("STUDENT", "Sinh viên", null);
		leader = buildStudent(101L, "leader@portal.local", "Trưởng Nhóm", "SV001", studentRole);
		teammate = buildStudent(102L, "member@portal.local", "Thành Viên", "SV002", studentRole);

		CourseClass cls = new CourseClass("IT3100-01", "IT3100", "OOAD", "20252", lecturer, "EXT-01");
		ReflectionTestUtils.setField(cls, "id", 20L);

		Role entRole = new Role("ENTERPRISE", "Doanh nghiệp", null);
		User entUser = new User("ent@corp.vn", "hash", "DN ABC", null, AccountStatus.ACTIVE, entRole);
		ReflectionTestUtils.setField(entUser, "id", 30L);
		Enterprise enterprise = new Enterprise(entUser, "DN ABC", "0101010101", "Rep", null, null, null);
		ReflectionTestUtils.setField(enterprise, "userId", 30L);

		Requirement req = new Requirement(enterprise, "Req", "Desc", "Obj", "Java", "Web", RequirementStatus.PUBLISHED,
				Instant.now().plusSeconds(86400 * 10), Instant.now().plusSeconds(86400 * 60));
		ReflectionTestUtils.setField(req, "id", 40L);

		RequirementReception reception = new RequirementReception(req, lecturer, Instant.now(), null);
		ReflectionTestUtils.setField(reception, "id", 50L);

		assignment = new Assignment(cls, reception, "Bài tập lớn", null, 1, 5, 2);
		ReflectionTestUtils.setField(assignment, "id", 60L);

		milestone = new AssignmentMilestone(assignment, null, "Mốc 1", "Báo cáo PDF", 1,
				Instant.now().plusSeconds(86400 * 7), 2);
		ReflectionTestUtils.setField(milestone, "id", 70L);

		group = new StudentGroup(assignment, "Nhóm Alpha", leader);
		ReflectionTestUtils.setField(group, "id", 80L);

		submissionFile = new FileMetadata("submission/2026/12/uuid-report.pdf", "portal-files", "report.pdf",
				"application/pdf", 2048L, "a".repeat(64), FilePurpose.SUBMISSION, leader.getUser());
		ReflectionTestUtils.setField(submissionFile, "id", 90L);
	}

	@Test
	void submitDeliverableAutoIncrementsVersionUpdatesProgressAndNotifiesLecturerAndTeammates() {
		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(70L)).thenReturn(Optional.of(milestone));
		when(memberRepository.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 101L))
				.thenReturn(Optional.of(new StudentGroupMember(group, leader, Instant.now())));
		when(submissionRepository.findWithDetailsByIdempotencyKey("idem-1")).thenReturn(Optional.empty());
		when(submissionRepository.countByGroupIdAndAssignmentMilestoneId(80L, 70L)).thenReturn(0L);
		when(fileMetadataRepository.findById(90L)).thenReturn(Optional.of(submissionFile));
		when(studentRepository.findById(101L)).thenReturn(Optional.of(leader));
		when(submissionRepository.save(any(Submission.class))).thenAnswer(inv -> {
			Submission s = inv.getArgument(0);
			ReflectionTestUtils.setField(s, "id", 500L);
			return s;
		});
		when(progressRepository.findByGroupIdAndAssignmentMilestoneId(80L, 70L)).thenReturn(Optional.empty());
		when(progressRepository.save(any(MilestoneProgress.class))).thenAnswer(inv -> inv.getArgument(0));
		when(memberRepository.findWithStudentByGroupIdOrderByJoinedAtAsc(80L))
				.thenReturn(List.of(new StudentGroupMember(group, leader, Instant.now()),
						new StudentGroupMember(group, teammate, Instant.now())));

		SubmissionResponse res = service.submitDeliverable(101L, 70L,
				new SubmitDeliverableRequest(90L, "Bản v1", "idem-1"), null);

		assertThat(res.id()).isEqualTo(500L);
		assertThat(res.versionNumber()).isEqualTo(1);
		assertThat(res.fileId()).isEqualTo(90L);
		verify(progressRepository).save(any(MilestoneProgress.class));

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<NotificationCommand>> captor = ArgumentCaptor.forClass(List.class);
		verify(notificationService).sendBatch(captor.capture());
		assertThat(captor.getValue()).hasSize(2)
				.allMatch(c -> c.eventType() == NotificationEventType.SUBMISSION_UPLOADED);
	}

	@Test
	void submitDeliverableReturnsExistingSubmissionOnRepeatedIdempotencyKey() {
		Submission existing = new Submission(group, milestone, 1, submissionFile, leader, "v1", "idem-dup",
				Instant.now());
		ReflectionTestUtils.setField(existing, "id", 501L);

		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(70L)).thenReturn(Optional.of(milestone));
		when(memberRepository.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 101L))
				.thenReturn(Optional.of(new StudentGroupMember(group, leader, Instant.now())));
		when(submissionRepository.findWithDetailsByIdempotencyKey("idem-dup")).thenReturn(Optional.of(existing));

		SubmissionResponse res = service.submitDeliverable(101L, 70L, new SubmitDeliverableRequest(90L, "v1", null),
				"idem-dup");

		assertThat(res.id()).isEqualTo(501L);
		assertThat(res.versionNumber()).isEqualTo(1);
		verify(submissionRepository, never()).save(any());
	}

	@Test
	void submitDeliverableRejectsNonLeaderMember() {
		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(70L)).thenReturn(Optional.of(milestone));
		when(memberRepository.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 102L))
				.thenReturn(Optional.of(new StudentGroupMember(group, teammate, Instant.now())));

		assertThatThrownBy(
				() -> service.submitDeliverable(102L, 70L, new SubmitDeliverableRequest(90L, null, null), null))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.FORBIDDEN);
	}

	@Test
	void submitDeliverableRejectsOverdueMilestoneAndExceededQuota() {
		AssignmentMilestone overdueMilestone = new AssignmentMilestone(assignment, null, "Quá hạn", null, 1,
				Instant.now().minusSeconds(3600), 2);
		ReflectionTestUtils.setField(overdueMilestone, "id", 71L);
		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(71L))
				.thenReturn(Optional.of(overdueMilestone));
		when(memberRepository.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 101L))
				.thenReturn(Optional.of(new StudentGroupMember(group, leader, Instant.now())));

		assertThatThrownBy(
				() -> service.submitDeliverable(101L, 71L, new SubmitDeliverableRequest(90L, null, null), null))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.CONFLICT);

		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(70L)).thenReturn(Optional.of(milestone));
		when(submissionRepository.countByGroupIdAndAssignmentMilestoneId(80L, 70L)).thenReturn(2L);

		assertThatThrownBy(
				() -> service.submitDeliverable(101L, 70L, new SubmitDeliverableRequest(90L, null, null), null))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.CONFLICT);
	}

	@Test
	void submitDeliverableRejectsWrongFilePurposeAndForeignFile() {
		FileMetadata wrongPurpose = new FileMetadata("avatar/2026/12/a.png", "portal-files", "a.png", "image/png", 100L,
				"b".repeat(64), FilePurpose.ENTERPRISE_PROOF, leader.getUser());
		ReflectionTestUtils.setField(wrongPurpose, "id", 91L);

		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(70L)).thenReturn(Optional.of(milestone));
		when(memberRepository.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 101L))
				.thenReturn(Optional.of(new StudentGroupMember(group, leader, Instant.now())));
		when(submissionRepository.countByGroupIdAndAssignmentMilestoneId(80L, 70L)).thenReturn(0L);
		when(fileMetadataRepository.findById(91L)).thenReturn(Optional.of(wrongPurpose));

		assertThatThrownBy(
				() -> service.submitDeliverable(101L, 70L, new SubmitDeliverableRequest(91L, null, null), null))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.BAD_REQUEST);

		FileMetadata foreignFile = new FileMetadata("submission/2026/12/b.pdf", "portal-files", "b.pdf",
				"application/pdf", 100L, "c".repeat(64), FilePurpose.SUBMISSION, teammate.getUser());
		ReflectionTestUtils.setField(foreignFile, "id", 92L);
		when(fileMetadataRepository.findById(92L)).thenReturn(Optional.of(foreignFile));

		assertThatThrownBy(
				() -> service.submitDeliverable(101L, 70L, new SubmitDeliverableRequest(92L, null, null), null))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.FORBIDDEN);
	}

	@Test
	void updateMilestoneProgressCreatesProgressForGroupMember() {
		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(70L)).thenReturn(Optional.of(milestone));
		when(memberRepository.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 102L))
				.thenReturn(Optional.of(new StudentGroupMember(group, teammate, Instant.now())));
		when(studentRepository.findById(102L)).thenReturn(Optional.of(teammate));
		when(submissionRepository.countByGroupIdAndAssignmentMilestoneId(80L, 70L)).thenReturn(0L);
		when(progressRepository.findByGroupIdAndAssignmentMilestoneId(80L, 70L)).thenReturn(Optional.empty());
		when(progressRepository.save(any(MilestoneProgress.class))).thenAnswer(inv -> {
			MilestoneProgress mp = inv.getArgument(0);
			ReflectionTestUtils.setField(mp, "id", 600L);
			return mp;
		});

		MilestoneProgressResponse res = service.updateMilestoneProgress(102L, 70L,
				new UpdateMilestoneProgressRequest(65, "Đang hoàn thiện phần thiết kế"));

		assertThat(res.id()).isEqualTo(600L);
		assertThat(res.progressPercent()).isEqualTo(65);
		assertThat(res.status()).isEqualTo(ProgressStatus.IN_PROGRESS);
	}

	private Student buildStudent(Long id, String email, String fullName, String code, Role role) {
		User user = new User(email, "hash", fullName, null, AccountStatus.ACTIVE, role);
		ReflectionTestUtils.setField(user, "id", id);
		Student student = new Student(user, code, "CNTT", "K67");
		ReflectionTestUtils.setField(student, "userId", id);
		return student;
	}
}
