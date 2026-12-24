package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.IProjectWorkspace;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ModerateCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.OpenChannelRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.PostCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionChannelResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentEvent;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentResponse;
import com.ooad.portal.application.courseprojectdelivery.internal.discussion.DiscussionEventProducer;
import com.ooad.portal.common.audit.AuditEventCommand;
import com.ooad.portal.common.audit.AuditEventPublisher;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.communication.ChannelType;
import com.ooad.portal.domain.communication.Comment;
import com.ooad.portal.domain.communication.DiscussionChannel;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.communication.CommentRepository;
import com.ooad.portal.persistence.repository.communication.DiscussionChannelRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service implementing 4-channel role-scoped
 * discussions, Persist-before-Publish ordered comment persistence, reconnect
 * sequence replay, and soft-delete moderation (UC15, P1-12). External callers
 * MUST go through {@link IProjectWorkspace}.
 *
 * @author @Sonsiunhan
 */
@Service
class DiscussionService {

	private final DiscussionChannelRepository channelRepository;
	private final CommentRepository commentRepository;
	private final RequirementRepository requirementRepository;
	private final RequirementReceptionRepository receptionRepository;
	private final AssignmentRepository assignmentRepository;
	private final StudentGroupRepository studentGroupRepository;
	private final StudentGroupMemberRepository memberRepository;
	private final UserRepository userRepository;
	private final DiscussionEventProducer eventProducer;
	private final ObjectProvider<AuditEventPublisher> auditEventPublisherProvider;

	@Autowired
	DiscussionService(DiscussionChannelRepository channelRepository, CommentRepository commentRepository,
			RequirementRepository requirementRepository, RequirementReceptionRepository receptionRepository,
			AssignmentRepository assignmentRepository, StudentGroupRepository studentGroupRepository,
			StudentGroupMemberRepository memberRepository, UserRepository userRepository,
			DiscussionEventProducer eventProducer, ObjectProvider<AuditEventPublisher> auditEventPublisherProvider) {
		this.channelRepository = channelRepository;
		this.commentRepository = commentRepository;
		this.requirementRepository = requirementRepository;
		this.receptionRepository = receptionRepository;
		this.assignmentRepository = assignmentRepository;
		this.studentGroupRepository = studentGroupRepository;
		this.memberRepository = memberRepository;
		this.userRepository = userRepository;
		this.eventProducer = eventProducer;
		this.auditEventPublisherProvider = auditEventPublisherProvider;
	}

	DiscussionService(DiscussionChannelRepository channelRepository, CommentRepository commentRepository,
			RequirementRepository requirementRepository, RequirementReceptionRepository receptionRepository,
			AssignmentRepository assignmentRepository, StudentGroupRepository studentGroupRepository,
			StudentGroupMemberRepository memberRepository, UserRepository userRepository,
			DiscussionEventProducer eventProducer) {
		this(channelRepository, commentRepository, requirementRepository, receptionRepository, assignmentRepository,
				studentGroupRepository, memberRepository, userRepository, eventProducer, null);
	}

	/**
	 * Opens (or retrieves existing) discussion channel after verifying role-scoped
	 * access for the requested {@link ChannelType} (UC15).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	DiscussionChannelResponse openOrGetChannel(Long requesterUserId, String requesterRoleCode,
			OpenChannelRequest request) {
		ChannelType type = request.channelType();
		Long targetId = request.targetId();

		DiscussionChannel channel = switch (type) {
			case ENTERPRISE_LECTURER -> openEnterpriseLecturerChannel(requesterUserId, requesterRoleCode, targetId);
			case LECTURER_CLASS -> openLecturerClassChannel(requesterUserId, requesterRoleCode, targetId);
			case CLASS_TRILATERAL -> openClassTrilateralChannel(requesterUserId, requesterRoleCode, targetId);
			case GROUP_INTERNAL ->
				openGroupChannel(requesterUserId, requesterRoleCode, targetId, ChannelType.GROUP_INTERNAL);
			case PROJECT_TRILATERAL ->
				openGroupChannel(requesterUserId, requesterRoleCode, targetId, ChannelType.PROJECT_TRILATERAL);
		};
		return DiscussionChannelResponse.from(channel);
	}

	@Transactional(readOnly = true)
	PageResponse<DiscussionCommentResponse> getChannelComments(Long requesterUserId, String requesterRoleCode,
			Long channelId, Long afterSequence, Pageable pageable) {
		DiscussionChannel channel = loadChannelWithScope(channelId);
		ensureChannelAccess(channel, requesterUserId, requesterRoleCode);

		if (afterSequence != null && afterSequence >= 0) {
			List<DiscussionCommentResponse> replayed = commentRepository
					.findWithAuthorByChannelIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(channelId,
							afterSequence)
					.stream().map(DiscussionCommentResponse::from).toList();
			return new PageResponse<>(replayed, 0, replayed.size(), replayed.size(), replayed.isEmpty() ? 0 : 1, false);
		}

		Page<DiscussionCommentResponse> page = commentRepository
				.findWithAuthorByChannelIdOrderBySequenceNumberAsc(channelId, pageable)
				.map(DiscussionCommentResponse::from);
		return PageResponse.from(page);
	}

	/**
	 * Persists a new comment with an atomically incremented per-channel sequence
	 * number and publishes a Kafka event after commit (Persist-before-Publish,
	 * UC15, P1-12).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	DiscussionCommentResponse postComment(Long authorUserId, String authorRoleCode, Long channelId,
			PostCommentRequest request) {
		DiscussionChannel scopeChannel = loadChannelWithScope(channelId);
		ensureChannelAccess(scopeChannel, authorUserId, authorRoleCode);

		// Lock channel row to guarantee strictly monotonic sequence_number per channel
		DiscussionChannel lockedChannel = channelRepository.findByIdForUpdate(channelId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy kênh thảo luận"));

		User author = userRepository.findWithRoleById(authorUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản người dùng"));

		long nextSequence = commentRepository.findTopByChannelIdOrderBySequenceNumberDesc(channelId)
				.map(last -> last.getSequenceNumber() + 1L).orElse(1L);

		Comment saved = commentRepository
				.save(new Comment(lockedChannel, author, request.content().trim(), nextSequence));
		DiscussionCommentResponse response = DiscussionCommentResponse.from(saved);

		eventProducer.publishAfterCommit(new DiscussionCommentEvent(UUID.randomUUID().toString(),
				DiscussionCommentEvent.EVENT_COMMENT_CREATED, channelId, response, Instant.now()));
		return response;
	}

	/**
	 * Soft-deletes a violating comment, preserves audit fields, masks visible
	 * content, and broadcasts a moderation event via Kafka (UC15).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	DiscussionCommentResponse moderateComment(Long moderatorUserId, String moderatorRoleCode, Long commentId,
			ModerateCommentRequest request) {
		Comment comment = commentRepository.findWithDetailsById(commentId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bình luận"));
		DiscussionChannel scopeChannel = loadChannelWithScope(comment.getChannel().getId());
		ensureModerationAccess(scopeChannel, moderatorUserId, moderatorRoleCode);

		if (comment.isDeleted()) {
			throw new BusinessException(ErrorCode.CONFLICT, "Bình luận này đã được kiểm duyệt ẩn trước đó");
		}

		User moderator = userRepository.findById(moderatorUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản kiểm duyệt"));
		Instant moderatedAt = Instant.now();
		comment.moderate(moderator, request.reason().trim(), moderatedAt);
		Comment saved = commentRepository.save(comment);
		DiscussionCommentResponse response = DiscussionCommentResponse.from(saved);

		eventProducer.publishAfterCommit(new DiscussionCommentEvent(UUID.randomUUID().toString(),
				DiscussionCommentEvent.EVENT_COMMENT_MODERATED, scopeChannel.getId(), response, moderatedAt));
		AuditEventPublisher auditPublisher = auditEventPublisherProvider != null
				? auditEventPublisherProvider.getIfAvailable()
				: null;
		if (auditPublisher != null) {
			auditPublisher.recordAsync(new AuditEventCommand(moderatedAt, moderatorUserId, "COMMENT_MODERATED",
					"COMMENT", String.valueOf(saved.getId()), "internal", 200, "SUCCESS",
					"Moderated comment in channel " + scopeChannel.getId() + ": " + request.reason().trim()));
		}
		return response;
	}

	private DiscussionChannel openEnterpriseLecturerChannel(Long userId, String roleCode, Long requirementId) {
		Requirement requirement = requirementRepository.findWithEnterpriseById(requirementId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu dự án"));
		ensureEnterpriseLecturerAccess(requirement, userId, roleCode);
		return channelRepository.findByChannelTypeAndRequirementId(ChannelType.ENTERPRISE_LECTURER, requirementId)
				.orElseGet(() -> channelRepository.save(new DiscussionChannel(ChannelType.ENTERPRISE_LECTURER,
						requirement, null, null, "Trao đổi DN - GV: " + requirement.getTitle())));
	}

	private DiscussionChannel openLecturerClassChannel(Long userId, String roleCode, Long assignmentId) {
		Assignment assignment = assignmentRepository.findWithDetailsById(assignmentId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bài tập lớp học phần"));
		ensureLecturerClassAccess(assignment, userId, roleCode);
		return channelRepository.findByChannelTypeAndAssignmentId(ChannelType.LECTURER_CLASS, assignmentId)
				.orElseGet(() -> channelRepository.save(new DiscussionChannel(ChannelType.LECTURER_CLASS, null,
						assignment, null,
						"Thảo luận lớp " + assignment.getCourseClass().getClassCode() + ": " + assignment.getTitle())));
	}

	private DiscussionChannel openClassTrilateralChannel(Long userId, String roleCode, Long assignmentId) {
		Assignment assignment = assignmentRepository.findWithDetailsById(assignmentId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bài tập lớp học phần"));
		ensureClassTrilateralAccess(assignment, userId, roleCode);
		return channelRepository.findByChannelTypeAndAssignmentId(ChannelType.CLASS_TRILATERAL, assignmentId)
				.orElseGet(() -> channelRepository.save(
						new DiscussionChannel(ChannelType.CLASS_TRILATERAL, null, assignment, null, "Hỏi đáp 3 bên lớp "
								+ assignment.getCourseClass().getClassCode() + ": " + assignment.getTitle())));
	}

	private DiscussionChannel openGroupChannel(Long userId, String roleCode, Long groupId, ChannelType type) {
		StudentGroup group = studentGroupRepository.findWithWorkspaceDetailsById(groupId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy nhóm sinh viên"));
		if (type == ChannelType.GROUP_INTERNAL) {
			ensureGroupInternalAccess(group, userId, roleCode);
		} else {
			ensureTrilateralAccess(group, userId, roleCode);
		}
		String prefix = type == ChannelType.GROUP_INTERNAL ? "Nội bộ nhóm: " : "Trao đổi 3 bên: ";
		return channelRepository.findByChannelTypeAndGroupId(type, groupId).orElseGet(
				() -> channelRepository.save(new DiscussionChannel(type, null, null, group, prefix + group.getName())));
	}

	private DiscussionChannel loadChannelWithScope(Long channelId) {
		return channelRepository.findWithScopeDetailsById(channelId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy kênh thảo luận"));
	}

	private void ensureChannelAccess(DiscussionChannel channel, Long userId, String roleCode) {
		switch (channel.getChannelType()) {
			case ENTERPRISE_LECTURER -> ensureEnterpriseLecturerAccess(channel.getRequirement(), userId, roleCode);
			case LECTURER_CLASS -> ensureLecturerClassAccess(channel.getAssignment(), userId, roleCode);
			case CLASS_TRILATERAL -> ensureClassTrilateralAccess(channel.getAssignment(), userId, roleCode);
			case GROUP_INTERNAL -> ensureGroupInternalAccess(channel.getGroup(), userId, roleCode);
			case PROJECT_TRILATERAL -> ensureTrilateralAccess(channel.getGroup(), userId, roleCode);
		}
	}

	private void ensureEnterpriseLecturerAccess(Requirement requirement, Long userId, String roleCode) {
		if ("ADMIN".equals(roleCode)) {
			return;
		}
		boolean isEnterpriseOwner = requirement.getEnterprise().getUserId().equals(userId);
		boolean isReceivingLecturer = receptionRepository.existsByRequirementIdAndLecturerUserId(requirement.getId(),
				userId);
		if (!isEnterpriseOwner && !isReceivingLecturer) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Chỉ doanh nghiệp sở hữu yêu cầu và giảng viên đã tiếp nhận mới được truy cập kênh này");
		}
	}

	private void ensureLecturerClassAccess(Assignment assignment, Long userId, String roleCode) {
		if ("ADMIN".equals(roleCode)) {
			return;
		}
		boolean isClassLecturer = assignment.getCourseClass().getLecturer().getUserId().equals(userId);
		boolean isEnrolledStudent = assignment.getCourseClass().getStudents().stream()
				.anyMatch(s -> s.getUserId().equals(userId));
		if (!isClassLecturer && !isEnrolledStudent) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Chỉ giảng viên phụ trách và sinh viên thuộc lớp học phần mới được truy cập kênh này");
		}
	}

	private void ensureClassTrilateralAccess(Assignment assignment, Long userId, String roleCode) {
		if ("ADMIN".equals(roleCode)) {
			return;
		}
		boolean isClassLecturer = assignment.getCourseClass().getLecturer().getUserId().equals(userId);
		boolean isEnrolledStudent = assignment.getCourseClass().getStudents().stream()
				.anyMatch(s -> s.getUserId().equals(userId));
		boolean isEnterprise = assignment.getReception().getRequirement().getEnterprise().getUserId().equals(userId);
		if (!isClassLecturer && !isEnrolledStudent && !isEnterprise) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Chỉ doanh nghiệp, giảng viên phụ trách và sinh viên thuộc lớp học phần mới được truy cập kênh này");
		}
	}

	private void ensureGroupInternalAccess(StudentGroup group, Long userId, String roleCode) {
		if ("ADMIN".equals(roleCode)) {
			return;
		}
		if (!memberRepository.existsByGroupIdAndStudentUserId(group.getId(), userId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Chỉ thành viên trong nhóm mới được truy cập kênh thảo luận nội bộ nhóm");
		}
	}

	private void ensureTrilateralAccess(StudentGroup group, Long userId, String roleCode) {
		if ("ADMIN".equals(roleCode)) {
			return;
		}
		boolean isMember = memberRepository.existsByGroupIdAndStudentUserId(group.getId(), userId);
		boolean isLecturer = group.getAssignment().getCourseClass().getLecturer().getUserId().equals(userId);
		boolean isEnterprise = group.getAssignment().getReception().getRequirement().getEnterprise().getUserId()
				.equals(userId);
		if (!isMember && !isLecturer && !isEnterprise) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Bạn không thuộc phạm vi 3 bên (Nhóm SV - Giảng viên - Doanh nghiệp) của kênh này");
		}
	}

	private void ensureModerationAccess(DiscussionChannel channel, Long userId, String roleCode) {
		if ("ADMIN".equals(roleCode)) {
			return;
		}
		boolean allowed = switch (channel.getChannelType()) {
			case ENTERPRISE_LECTURER ->
				receptionRepository.existsByRequirementIdAndLecturerUserId(channel.getRequirement().getId(), userId);
			case LECTURER_CLASS, CLASS_TRILATERAL ->
				channel.getAssignment().getCourseClass().getLecturer().getUserId().equals(userId);
			case GROUP_INTERNAL, PROJECT_TRILATERAL ->
				channel.getGroup().getAssignment().getCourseClass().getLecturer().getUserId().equals(userId);
		};
		if (!allowed) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Bạn không có quyền kiểm duyệt bình luận trên kênh thảo luận này");
		}
	}
}
