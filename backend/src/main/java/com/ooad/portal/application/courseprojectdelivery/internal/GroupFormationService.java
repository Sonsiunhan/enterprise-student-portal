package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.request.CreateGroupRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.InviteMemberRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.RespondInvitationRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.TransferLeaderRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupInvitationResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.StudentGroupResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.classandgroup.GroupInvitation;
import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.InvitationStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.GroupInvitationRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service implementing student group creation,
 * expiring classmate invitations, leadership transfer, and safe leave/disband
 * rules (UC16, P1-07). External callers MUST go through
 * {@link ICourseDelivery}.
 *
 * @author @Sonsiunhan
 */
@Service
class GroupFormationService {

	private static final int DEFAULT_INVITATION_EXPIRY_HOURS = 72;

	private final AssignmentRepository assignmentRepository;
	private final StudentRepository studentRepository;
	private final StudentGroupRepository studentGroupRepository;
	private final StudentGroupMemberRepository memberRepository;
	private final GroupInvitationRepository invitationRepository;
	private final SubmissionRepository submissionRepository;
	private final INotificationService notificationService;

	GroupFormationService(AssignmentRepository assignmentRepository, StudentRepository studentRepository,
			StudentGroupRepository studentGroupRepository, StudentGroupMemberRepository memberRepository,
			GroupInvitationRepository invitationRepository, SubmissionRepository submissionRepository,
			INotificationService notificationService) {
		this.assignmentRepository = assignmentRepository;
		this.studentRepository = studentRepository;
		this.studentGroupRepository = studentGroupRepository;
		this.memberRepository = memberRepository;
		this.invitationRepository = invitationRepository;
		this.submissionRepository = submissionRepository;
		this.notificationService = notificationService;
	}

	/**
	 * Creates a new active group for an enrolled student who does not yet belong to
	 * any active group in the target assignment (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	StudentGroupResponse createGroup(Long studentUserId, CreateGroupRequest request) {
		Assignment assignment = assignmentRepository.findWithDetailsById(request.assignmentId())
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bài tập lớp học phần"));
		ensureAssignmentOpenForGroupChanges(assignment);

		CourseClass courseClass = assignment.getCourseClass();
		Student creator = loadEnrolledStudent(courseClass, studentUserId,
				"Bạn không thuộc danh sách sinh viên của lớp học phần này");

		if (memberRepository.existsByGroupAssignmentIdAndGroupStatusAndStudentUserId(assignment.getId(),
				GroupStatus.ACTIVE, studentUserId)) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Bạn đã tham gia một nhóm đang hoạt động trong bài tập này");
		}

		String cleanName = request.name().trim();
		if (studentGroupRepository.existsByAssignmentIdAndNameIgnoreCaseAndStatus(assignment.getId(), cleanName,
				GroupStatus.ACTIVE)) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Tên nhóm '" + cleanName + "' đã tồn tại trong bài tập này");
		}

		StudentGroup group = studentGroupRepository.save(new StudentGroup(assignment, cleanName, creator));
		StudentGroupMember leaderMember = memberRepository.save(new StudentGroupMember(group, creator, Instant.now()));
		return StudentGroupResponse.from(group, List.of(leaderMember), List.of());
	}

	@Transactional(readOnly = true)
	StudentGroupResponse getGroupDetail(Long requesterUserId, Long groupId) {
		StudentGroup group = loadGroupWithDetails(groupId);
		boolean isMember = memberRepository.existsByGroupIdAndStudentUserId(groupId, requesterUserId);
		boolean isClassLecturer = group.getAssignment().getCourseClass().getLecturer().getUserId()
				.equals(requesterUserId);
		if (!isMember && !isClassLecturer) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền xem chi tiết nhóm này");
		}
		return toGroupResponse(group);
	}

	@Transactional(readOnly = true)
	List<StudentGroupResponse> listMyGroups(Long studentUserId, Long assignmentId) {
		if (assignmentId != null) {
			return memberRepository.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(assignmentId,
					GroupStatus.ACTIVE, studentUserId).map(m -> List.of(toGroupResponse(m.getGroup())))
					.orElseGet(List::of);
		}
		return memberRepository.findByStudentUserIdAndGroupStatusOrderByJoinedAtDesc(studentUserId, GroupStatus.ACTIVE)
				.stream().map(m -> toGroupResponse(m.getGroup())).toList();
	}

	/**
	 * Issues an expiring invitation from the group leader to an enrolled classmate
	 * and dispatches a Kafka notification (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	GroupInvitationResponse inviteMember(Long leaderUserId, Long groupId, InviteMemberRequest request) {
		StudentGroup group = loadActiveGroupOwnedByLeader(leaderUserId, groupId);
		Assignment assignment = group.getAssignment();
		ensureAssignmentOpenForGroupChanges(assignment);

		Long invitedStudentId = request.invitedStudentId();
		if (leaderUserId.equals(invitedStudentId)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Không thể tự gửi lời mời vào nhóm cho chính mình");
		}

		long currentMembers = memberRepository.countByGroupId(groupId);
		if (currentMembers >= assignment.getMaxGroupSize()) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Nhóm đã đạt số lượng thành viên tối đa (" + assignment.getMaxGroupSize() + ")");
		}

		Student invitedStudent = loadEnrolledStudent(assignment.getCourseClass(), invitedStudentId,
				"Sinh viên được mời không thuộc lớp học phần này");

		if (memberRepository.existsByGroupAssignmentIdAndGroupStatusAndStudentUserId(assignment.getId(),
				GroupStatus.ACTIVE, invitedStudentId)) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Sinh viên được mời đã thuộc một nhóm đang hoạt động trong bài tập này");
		}

		Instant now = Instant.now();
		if (invitationRepository.existsByGroupIdAndInvitedStudentUserIdAndStatusAndExpiresAtAfter(groupId,
				invitedStudentId, InvitationStatus.INVITATION_PENDING, now)) {
			throw new BusinessException(ErrorCode.CONFLICT, "Đã tồn tại lời mời đang chờ phản hồi cho sinh viên này");
		}

		int expiryHours = request.expiresInHours() != null ? request.expiresInHours() : DEFAULT_INVITATION_EXPIRY_HOURS;
		Instant expiresAt = now.plus(Duration.ofHours(expiryHours));
		GroupInvitation saved = invitationRepository
				.save(new GroupInvitation(group, invitedStudent, group.getLeader(), expiresAt));

		User invitedUser = invitedStudent.getUser();
		notificationService.send(new NotificationCommand(invitedUser.getId(), invitedUser.getEmail(),
				NotificationEventType.GROUP_INVITATION_SENT, NotificationChannel.BOTH,
				"Lời mời tham gia nhóm " + group.getName(),
				"Trưởng nhóm " + group.getLeader().getUser().getFullName() + " đã mời bạn tham gia nhóm \""
						+ group.getName() + "\" cho bài tập \"" + assignment.getTitle() + "\".",
				"GROUP_INVITATION", saved.getId()));

		return GroupInvitationResponse.from(saved);
	}

	@Transactional(readOnly = true)
	List<GroupInvitationResponse> listMyPendingInvitations(Long studentUserId) {
		Instant now = Instant.now();
		return invitationRepository
				.findWithDetailsByInvitedStudentUserIdAndStatusOrderByCreatedAtDesc(studentUserId,
						InvitationStatus.INVITATION_PENDING)
				.stream().filter(inv -> inv.getExpiresAt().isAfter(now)).map(GroupInvitationResponse::from).toList();
	}

	/**
	 * Processes an invitee's ACCEPTED or DECLINED response, automatically expiring
	 * overdue invitations and declining competing invitations upon acceptance
	 * (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional(noRollbackFor = BusinessException.class)
	GroupInvitationResponse respondToInvitation(Long studentUserId, Long invitationId,
			RespondInvitationRequest request) {
		InvitationStatus decision = request.decision();
		if (decision != InvitationStatus.ACCEPTED && decision != InvitationStatus.DECLINED) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Quyết định phản hồi chỉ chấp nhận ACCEPTED hoặc DECLINED");
		}

		GroupInvitation invitation = invitationRepository.findWithDetailsById(invitationId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy lời mời tham gia nhóm"));
		if (!invitation.getInvitedStudent().getUserId().equals(studentUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền phản hồi lời mời của sinh viên khác");
		}
		if (invitation.getStatus() != InvitationStatus.INVITATION_PENDING) {
			throw new BusinessException(ErrorCode.CONFLICT, "Lời mời này đã được xử lý trước đó");
		}

		Instant now = Instant.now();
		if (invitation.getExpiresAt().isBefore(now)) {
			invitation.respond(InvitationStatus.EXPIRED, now);
			invitationRepository.save(invitation);
			throw new BusinessException(ErrorCode.CONFLICT, "Lời mời tham gia nhóm đã hết hạn");
		}

		StudentGroup group = invitation.getGroup();
		Assignment assignment = group.getAssignment();
		if (decision == InvitationStatus.ACCEPTED) {
			if (group.getStatus() != GroupStatus.ACTIVE) {
				throw new BusinessException(ErrorCode.CONFLICT, "Nhóm đã bị giải tán, không thể tham gia");
			}
			ensureAssignmentOpenForGroupChanges(assignment);
			if (memberRepository.countByGroupId(group.getId()) >= assignment.getMaxGroupSize()) {
				throw new BusinessException(ErrorCode.CONFLICT, "Nhóm đã đủ số lượng thành viên tối đa");
			}
			if (memberRepository.existsByGroupAssignmentIdAndGroupStatusAndStudentUserId(assignment.getId(),
					GroupStatus.ACTIVE, studentUserId)) {
				throw new BusinessException(ErrorCode.CONFLICT, "Bạn đã tham gia một nhóm khác trong bài tập này");
			}

			memberRepository.save(new StudentGroupMember(group, invitation.getInvitedStudent(), now));
			invitation.respond(InvitationStatus.ACCEPTED, now);
			invitationRepository.save(invitation);

			// Automatically decline other pending invitations for the same assignment
			List<GroupInvitation> competing = invitationRepository
					.findByGroupAssignmentIdAndInvitedStudentUserIdAndStatus(assignment.getId(), studentUserId,
							InvitationStatus.INVITATION_PENDING);
			for (GroupInvitation other : competing) {
				if (!other.getId().equals(invitation.getId())) {
					other.respond(InvitationStatus.DECLINED, now);
				}
			}
			if (!competing.isEmpty()) {
				invitationRepository.saveAll(competing);
			}
		} else {
			invitation.respond(InvitationStatus.DECLINED, now);
			invitationRepository.save(invitation);
		}

		User leaderUser = group.getLeader().getUser();
		String decisionLabel = decision == InvitationStatus.ACCEPTED ? "chấp nhận" : "từ chối";
		notificationService
				.send(new NotificationCommand(leaderUser.getId(), leaderUser.getEmail(),
						NotificationEventType.GROUP_INVITATION_RESPONDED, NotificationChannel.BOTH,
						"Phản hồi lời mời vào nhóm " + group.getName(),
						"Sinh viên " + invitation.getInvitedStudent().getUser().getFullName() + " đã " + decisionLabel
								+ " lời mời tham gia nhóm \"" + group.getName() + "\".",
						"STUDENT_GROUP", group.getId()));

		return GroupInvitationResponse.from(invitation);
	}

	/**
	 * Allows a regular member to leave an active unlocked group. Leaders must
	 * transfer leadership before leaving, or disband if they are the sole member
	 * (UC16, P1-07).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	void leaveGroup(Long studentUserId, Long groupId) {
		StudentGroup group = loadGroupWithDetails(groupId);
		ensureGroupActiveAndUnlocked(group);

		if (!memberRepository.existsByGroupIdAndStudentUserId(groupId, studentUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không phải là thành viên của nhóm này");
		}

		if (group.getLeader().getUserId().equals(studentUserId)) {
			long memberCount = memberRepository.countByGroupId(groupId);
			if (memberCount > 1) {
				throw new BusinessException(ErrorCode.CONFLICT,
						"Trưởng nhóm phải chuyển quyền trưởng nhóm cho thành viên khác trước khi rời nhóm");
			}
			throw new BusinessException(ErrorCode.CONFLICT,
					"Bạn là thành viên duy nhất của nhóm; vui lòng sử dụng chức năng giải tán nhóm");
		}

		memberRepository.deleteByGroupIdAndStudentUserId(groupId, studentUserId);
	}

	/**
	 * Transfers leadership from the current leader to another active member of the
	 * same group (UC16, P1-07).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	StudentGroupResponse transferLeader(Long leaderUserId, Long groupId, TransferLeaderRequest request) {
		StudentGroup group = loadActiveGroupOwnedByLeader(leaderUserId, groupId);
		ensureAssignmentOpenForGroupChanges(group.getAssignment());

		Long newLeaderId = request.newLeaderStudentId();
		if (leaderUserId.equals(newLeaderId)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Sinh viên được chọn hiện đã là trưởng nhóm");
		}
		if (!memberRepository.existsByGroupIdAndStudentUserId(groupId, newLeaderId)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Chỉ có thể chuyển quyền trưởng nhóm cho thành viên đang thuộc nhóm");
		}

		Student newLeader = studentRepository.findById(newLeaderId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy hồ sơ sinh viên"));
		group.transferLeadership(newLeader);
		StudentGroup saved = studentGroupRepository.save(group);
		return toGroupResponse(saved);
	}

	/**
	 * Disbands an active unlocked group when only the leader remains and no
	 * submissions exist, expiring all pending invitations (UC16, P1-07).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	StudentGroupResponse disbandGroup(Long leaderUserId, Long groupId) {
		StudentGroup group = loadActiveGroupOwnedByLeader(leaderUserId, groupId);
		ensureAssignmentOpenForGroupChanges(group.getAssignment());

		long memberCount = memberRepository.countByGroupId(groupId);
		if (memberCount > 1) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Chỉ có thể giải tán nhóm khi nhóm chỉ còn duy nhất trưởng nhóm (hiện còn " + memberCount
							+ " thành viên)");
		}
		if (submissionRepository.existsByGroupId(groupId)) {
			throw new BusinessException(ErrorCode.CONFLICT, "Không thể giải tán nhóm đã có lịch sử nộp bài");
		}

		group.disband();
		StudentGroup saved = studentGroupRepository.save(group);
		memberRepository.deleteByGroupId(groupId);

		Instant now = Instant.now();
		List<GroupInvitation> pending = invitationRepository.findByGroupIdAndStatus(groupId,
				InvitationStatus.INVITATION_PENDING);
		for (GroupInvitation inv : pending) {
			inv.respond(InvitationStatus.EXPIRED, now);
		}
		if (!pending.isEmpty()) {
			invitationRepository.saveAll(pending);
		}

		return StudentGroupResponse.from(saved, List.of(), List.of());
	}

	private StudentGroup loadGroupWithDetails(Long groupId) {
		return studentGroupRepository.findWithDetailsById(groupId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy nhóm sinh viên"));
	}

	private StudentGroup loadActiveGroupOwnedByLeader(Long leaderUserId, Long groupId) {
		StudentGroup group = loadGroupWithDetails(groupId);
		if (group.getStatus() != GroupStatus.ACTIVE) {
			throw new BusinessException(ErrorCode.CONFLICT, "Nhóm sinh viên này đã bị giải tán");
		}
		if (!group.getLeader().getUserId().equals(leaderUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Chỉ trưởng nhóm mới có quyền thực hiện thao tác này");
		}
		return group;
	}

	private void ensureGroupActiveAndUnlocked(StudentGroup group) {
		if (group.getStatus() != GroupStatus.ACTIVE) {
			throw new BusinessException(ErrorCode.CONFLICT, "Nhóm sinh viên này đã bị giải tán");
		}
		ensureAssignmentOpenForGroupChanges(group.getAssignment());
	}

	private void ensureAssignmentOpenForGroupChanges(Assignment assignment) {
		if (assignment.getStatus() != AssignmentStatus.ACTIVE) {
			throw new BusinessException(ErrorCode.CONFLICT, "Bài tập lớp học phần hiện không còn hoạt động");
		}
		if (assignment.isGroupLocked()) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Danh sách nhóm của bài tập này đã bị khóa, không thể thay đổi thành viên");
		}
	}

	private Student loadEnrolledStudent(CourseClass courseClass, Long studentUserId, String notEnrolledMessage) {
		boolean enrolled = courseClass.getStudents().stream().anyMatch(s -> s.getUserId().equals(studentUserId));
		if (!enrolled) {
			throw new BusinessException(ErrorCode.FORBIDDEN, notEnrolledMessage);
		}
		return studentRepository.findById(studentUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy hồ sơ sinh viên"));
	}

	private StudentGroupResponse toGroupResponse(StudentGroup group) {
		List<StudentGroupMember> members = memberRepository.findWithStudentByGroupIdOrderByJoinedAtAsc(group.getId());
		Instant now = Instant.now();
		List<GroupInvitation> pending = invitationRepository
				.findWithDetailsByGroupIdAndStatusOrderByCreatedAtDesc(group.getId(),
						InvitationStatus.INVITATION_PENDING)
				.stream().filter(inv -> inv.getExpiresAt().isAfter(now)).toList();
		return StudentGroupResponse.from(group, members, pending);
	}
}
