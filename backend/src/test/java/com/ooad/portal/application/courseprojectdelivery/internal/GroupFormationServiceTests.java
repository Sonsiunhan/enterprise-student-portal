package com.ooad.portal.application.courseprojectdelivery.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.courseprojectdelivery.dto.request.CreateGroupRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.InviteMemberRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.RespondInvitationRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.TransferLeaderRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupInvitationResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.StudentGroupResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.classandgroup.GroupInvitation;
import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.InvitationStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.GroupInvitationRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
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
 * Unit tests for {@link GroupFormationService} covering group creation,
 * classmate invitations, expiration, P1-07 leadership transfer, and safe
 * leave/disband rules (SON-11, UC16).
 *
 * @author @Sonsiunhan
 */
class GroupFormationServiceTests {

	private AssignmentRepository assignmentRepository;
	private StudentRepository studentRepository;
	private StudentGroupRepository studentGroupRepository;
	private StudentGroupMemberRepository memberRepository;
	private GroupInvitationRepository invitationRepository;
	private SubmissionRepository submissionRepository;
	private INotificationService notificationService;

	private GroupFormationService service;

	private Student student1;
	private Student student2;
	private Student outsiderStudent;
	private Assignment assignment;
	private StudentGroup activeGroup;

	@BeforeEach
	void setUp() {
		assignmentRepository = mock(AssignmentRepository.class);
		studentRepository = mock(StudentRepository.class);
		studentGroupRepository = mock(StudentGroupRepository.class);
		memberRepository = mock(StudentGroupMemberRepository.class);
		invitationRepository = mock(GroupInvitationRepository.class);
		submissionRepository = mock(SubmissionRepository.class);
		notificationService = mock(INotificationService.class);

		service = new GroupFormationService(assignmentRepository, studentRepository, studentGroupRepository,
				memberRepository, invitationRepository, submissionRepository, notificationService);

		Role lecturerRole = new Role("LECTURER", "Giảng viên", null);
		User lecturerUser = new User("gv@portal.local", "hash", "GV A", null, AccountStatus.ACTIVE, lecturerRole);
		ReflectionTestUtils.setField(lecturerUser, "id", 10L);
		Lecturer lecturer = new Lecturer(lecturerUser, "GV01", "CNTT", "TS");
		ReflectionTestUtils.setField(lecturer, "userId", 10L);

		Role studentRole = new Role("STUDENT", "Sinh viên", null);
		student1 = buildStudent(101L, "sv1@portal.local", "Sinh viên 1", "20220001", studentRole);
		student2 = buildStudent(102L, "sv2@portal.local", "Sinh viên 2", "20220002", studentRole);
		outsiderStudent = buildStudent(103L, "sv3@portal.local", "Sinh viên Ngoài Lớp", "20220003", studentRole);

		CourseClass courseClass = new CourseClass("IT3100-01", "IT3100", "OOAD", "20252", lecturer, "EXT-01");
		ReflectionTestUtils.setField(courseClass, "id", 20L);
		courseClass.enrollStudent(student1);
		courseClass.enrollStudent(student2);

		Role entRole = new Role("ENTERPRISE", "Doanh nghiệp", null);
		User entUser = new User("ent@corp.vn", "hash", "DN ABC", null, AccountStatus.ACTIVE, entRole);
		ReflectionTestUtils.setField(entUser, "id", 30L);
		Enterprise enterprise = new Enterprise(entUser, "DN ABC", "0101010101", "Rep", null, null, null);
		ReflectionTestUtils.setField(enterprise, "userId", 30L);

		Requirement requirement = new Requirement(enterprise, "Req 1", "Desc", "Obj", "Java", "Web",
				RequirementStatus.PUBLISHED, Instant.now().plusSeconds(86400 * 10),
				Instant.now().plusSeconds(86400 * 60));
		ReflectionTestUtils.setField(requirement, "id", 40L);

		RequirementReception reception = new RequirementReception(requirement, lecturer, Instant.now(), null);
		ReflectionTestUtils.setField(reception, "id", 50L);

		assignment = new Assignment(courseClass, reception, "Bài tập lớn OOAD", null, 1, 3, 3);
		ReflectionTestUtils.setField(assignment, "id", 60L);

		activeGroup = new StudentGroup(assignment, "Nhóm Alpha", student1);
		ReflectionTestUtils.setField(activeGroup, "id", 70L);
	}

	@Test
	void createGroupSucceedsForEnrolledStudentAndAddsLeaderAsFirstMember() {
		when(assignmentRepository.findWithDetailsById(60L)).thenReturn(Optional.of(assignment));
		when(studentRepository.findById(101L)).thenReturn(Optional.of(student1));
		when(memberRepository.existsByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 101L))
				.thenReturn(false);
		when(studentGroupRepository.existsByAssignmentIdAndNameIgnoreCaseAndStatus(60L, "Nhóm Alpha",
				GroupStatus.ACTIVE)).thenReturn(false);
		when(studentGroupRepository.save(any(StudentGroup.class))).thenAnswer(inv -> {
			StudentGroup g = inv.getArgument(0);
			ReflectionTestUtils.setField(g, "id", 70L);
			return g;
		});
		when(memberRepository.save(any(StudentGroupMember.class))).thenAnswer(inv -> inv.getArgument(0));

		StudentGroupResponse response = service.createGroup(101L, new CreateGroupRequest(60L, "Nhóm Alpha"));

		assertThat(response.id()).isEqualTo(70L);
		assertThat(response.leaderUserId()).isEqualTo(101L);
		assertThat(response.memberCount()).isEqualTo(1);
		assertThat(response.members().get(0).leader()).isTrue();
	}

	@Test
	void createGroupRejectsStudentNotEnrolledInClass() {
		when(assignmentRepository.findWithDetailsById(60L)).thenReturn(Optional.of(assignment));

		assertThatThrownBy(
				() -> service.createGroup(outsiderStudent.getUserId(), new CreateGroupRequest(60L, "Nhóm Lạ")))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.FORBIDDEN);
	}

	@Test
	void inviteMemberSucceedsAndSendsKafkaNotification() {
		when(studentGroupRepository.findWithDetailsById(70L)).thenReturn(Optional.of(activeGroup));
		when(memberRepository.countByGroupId(70L)).thenReturn(1L);
		when(studentRepository.findById(102L)).thenReturn(Optional.of(student2));
		when(memberRepository.existsByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 102L))
				.thenReturn(false);
		when(invitationRepository.existsByGroupIdAndInvitedStudentUserIdAndStatusAndExpiresAtAfter(eq(70L), eq(102L),
				eq(InvitationStatus.INVITATION_PENDING), any(Instant.class))).thenReturn(false);
		when(invitationRepository.save(any(GroupInvitation.class))).thenAnswer(inv -> {
			GroupInvitation gi = inv.getArgument(0);
			ReflectionTestUtils.setField(gi, "id", 80L);
			return gi;
		});

		GroupInvitationResponse response = service.inviteMember(101L, 70L, new InviteMemberRequest(102L, 48));

		assertThat(response.id()).isEqualTo(80L);
		assertThat(response.status()).isEqualTo(InvitationStatus.INVITATION_PENDING);
		ArgumentCaptor<NotificationCommand> captor = ArgumentCaptor.forClass(NotificationCommand.class);
		verify(notificationService).send(captor.capture());
		assertThat(captor.getValue().eventType()).isEqualTo(NotificationEventType.GROUP_INVITATION_SENT);
		assertThat(captor.getValue().recipientUserId()).isEqualTo(102L);
	}

	@Test
	void respondAcceptRejectsExpiredInvitationAndMarksExpired() {
		GroupInvitation expired = new GroupInvitation(activeGroup, student2, student1,
				Instant.now().minusSeconds(3600));
		ReflectionTestUtils.setField(expired, "id", 81L);
		when(invitationRepository.findWithDetailsById(81L)).thenReturn(Optional.of(expired));

		assertThatThrownBy(
				() -> service.respondToInvitation(102L, 81L, new RespondInvitationRequest(InvitationStatus.ACCEPTED)))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.CONFLICT);
		assertThat(expired.getStatus()).isEqualTo(InvitationStatus.EXPIRED);
		verify(invitationRepository).save(expired);
	}

	@Test
	void respondAcceptAddsMemberDeclinesCompetingInvitationsAndNotifiesLeader() {
		GroupInvitation inv1 = new GroupInvitation(activeGroup, student2, student1, Instant.now().plusSeconds(3600));
		ReflectionTestUtils.setField(inv1, "id", 82L);
		GroupInvitation competing = new GroupInvitation(activeGroup, student2, student1,
				Instant.now().plusSeconds(3600));
		ReflectionTestUtils.setField(competing, "id", 83L);

		when(invitationRepository.findWithDetailsById(82L)).thenReturn(Optional.of(inv1));
		when(memberRepository.countByGroupId(70L)).thenReturn(1L);
		when(memberRepository.existsByGroupAssignmentIdAndGroupStatusAndStudentUserId(60L, GroupStatus.ACTIVE, 102L))
				.thenReturn(false);
		when(invitationRepository.findByGroupAssignmentIdAndInvitedStudentUserIdAndStatus(60L, 102L,
				InvitationStatus.INVITATION_PENDING)).thenReturn(List.of(competing));

		GroupInvitationResponse res = service.respondToInvitation(102L, 82L,
				new RespondInvitationRequest(InvitationStatus.ACCEPTED));

		assertThat(res.status()).isEqualTo(InvitationStatus.ACCEPTED);
		assertThat(competing.getStatus()).isEqualTo(InvitationStatus.DECLINED);
		verify(memberRepository).save(any(StudentGroupMember.class));
		verify(invitationRepository).saveAll(anyList());
		ArgumentCaptor<NotificationCommand> captor = ArgumentCaptor.forClass(NotificationCommand.class);
		verify(notificationService).send(captor.capture());
		assertThat(captor.getValue().eventType()).isEqualTo(NotificationEventType.GROUP_INVITATION_RESPONDED);
		assertThat(captor.getValue().recipientUserId()).isEqualTo(101L);
	}

	@Test
	void leaveGroupBlocksLeaderWhenOtherMembersRemain() {
		when(studentGroupRepository.findWithDetailsById(70L)).thenReturn(Optional.of(activeGroup));
		when(memberRepository.existsByGroupIdAndStudentUserId(70L, 101L)).thenReturn(true);
		when(memberRepository.countByGroupId(70L)).thenReturn(2L);

		assertThatThrownBy(() -> service.leaveGroup(101L, 70L)).isInstanceOf(BusinessException.class)
				.extracting(ex -> ((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
		verify(memberRepository, never()).deleteByGroupIdAndStudentUserId(any(), any());
	}

	@Test
	void transferLeaderUpdatesLeaderToActiveMember() {
		when(studentGroupRepository.findWithDetailsById(70L)).thenReturn(Optional.of(activeGroup));
		when(memberRepository.existsByGroupIdAndStudentUserId(70L, 102L)).thenReturn(true);
		when(studentRepository.findById(102L)).thenReturn(Optional.of(student2));
		when(studentGroupRepository.save(any(StudentGroup.class))).thenAnswer(inv -> inv.getArgument(0));
		when(memberRepository.findWithStudentByGroupIdOrderByJoinedAtAsc(70L))
				.thenReturn(List.of(new StudentGroupMember(activeGroup, student1, Instant.now()),
						new StudentGroupMember(activeGroup, student2, Instant.now())));
		when(invitationRepository.findWithDetailsByGroupIdAndStatusOrderByCreatedAtDesc(70L,
				InvitationStatus.INVITATION_PENDING)).thenReturn(List.of());

		StudentGroupResponse updated = service.transferLeader(101L, 70L, new TransferLeaderRequest(102L));

		assertThat(updated.leaderUserId()).isEqualTo(102L);
	}

	@Test
	void disbandGroupBlocksMultipleMembersAndSucceedsForSoleLeader() {
		when(studentGroupRepository.findWithDetailsById(70L)).thenReturn(Optional.of(activeGroup));
		when(memberRepository.countByGroupId(70L)).thenReturn(2L);

		assertThatThrownBy(() -> service.disbandGroup(101L, 70L)).isInstanceOf(BusinessException.class)
				.extracting(ex -> ((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.CONFLICT);

		// Now sole member with no submissions -> succeeds
		when(memberRepository.countByGroupId(70L)).thenReturn(1L);
		when(submissionRepository.existsByGroupId(70L)).thenReturn(false);
		when(studentGroupRepository.save(any(StudentGroup.class))).thenAnswer(inv -> inv.getArgument(0));
		when(invitationRepository.findByGroupIdAndStatus(70L, InvitationStatus.INVITATION_PENDING))
				.thenReturn(List.of());

		StudentGroupResponse disbanded = service.disbandGroup(101L, 70L);

		assertThat(disbanded.status()).isEqualTo(GroupStatus.DISBANDED);
		verify(memberRepository).deleteByGroupId(70L);
	}

	private Student buildStudent(Long id, String email, String fullName, String code, Role role) {
		User user = new User(email, "hash", fullName, null, AccountStatus.ACTIVE, role);
		ReflectionTestUtils.setField(user, "id", id);
		Student student = new Student(user, code, "CNTT", "K67");
		ReflectionTestUtils.setField(student, "userId", id);
		return student;
	}
}
