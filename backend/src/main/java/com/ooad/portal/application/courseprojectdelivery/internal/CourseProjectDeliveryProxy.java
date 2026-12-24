package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.IProjectEvaluation;
import com.ooad.portal.application.courseprojectdelivery.IProjectWorkspace;
import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignTaskRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.CreateGroupRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ExtendMilestoneDeadlineRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.InviteMemberRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ModerateCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.OpenChannelRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.PostCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.RespondInvitationRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SaveAcceptanceRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SaveGradeRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SubmitDeliverableRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.TransferLeaderRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateAssignmentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateMilestoneProgressRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AcceptanceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentMilestoneResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionChannelResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.EnterpriseSubmissionResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GradeResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupInvitationResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupMilestoneWorkspaceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerClassResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerGroupResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneEvaluationResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneProgressResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.RequirementReceptionResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.StudentGroupResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.SubmissionResponse;
import com.ooad.portal.common.dto.ExportFormat;
import com.ooad.portal.common.dto.ExportResult;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Thin package-private Subsystem Proxy (Facade + Delegation) implementing
 * {@link ICourseDelivery}, {@link IProjectWorkspace}, and
 * {@link IProjectEvaluation} for {@code Application.CourseProjectDelivery} ([7]
 * §2.3, UC12, UC13, UC14, UC15, UC16, UC17).
 *
 * @author Hieu
 * @author @Sonsiunhan
 */
@Service
class CourseProjectDeliveryProxy implements ICourseDelivery, IProjectWorkspace, IProjectEvaluation {

	private final RequirementReceptionService requirementReceptionService;
	private final TaskAssignmentService taskAssignmentService;
	private final GroupFormationService groupFormationService;
	private final SubmissionProgressService submissionProgressService;
	private final DiscussionService discussionService;
	private final ProjectEvaluationService projectEvaluationService;
	private final SubmissionEvaluationService submissionEvaluationService;

	CourseProjectDeliveryProxy(RequirementReceptionService requirementReceptionService,
			TaskAssignmentService taskAssignmentService, GroupFormationService groupFormationService,
			SubmissionProgressService submissionProgressService, DiscussionService discussionService,
			ProjectEvaluationService projectEvaluationService,
			SubmissionEvaluationService submissionEvaluationService) {
		this.requirementReceptionService = requirementReceptionService;
		this.taskAssignmentService = taskAssignmentService;
		this.groupFormationService = groupFormationService;
		this.submissionProgressService = submissionProgressService;
		this.discussionService = discussionService;
		this.projectEvaluationService = projectEvaluationService;
		this.submissionEvaluationService = submissionEvaluationService;
	}

	@Override
	public RequirementReceptionResponse receiveRequirement(Long requirementId, Long lecturerUserId,
			ReceiveRequirementRequest request) {
		return requirementReceptionService.receiveRequirement(requirementId, lecturerUserId, request);
	}

	@Override
	public void cancelReception(Long requirementId, Long lecturerUserId) {
		requirementReceptionService.cancelReception(requirementId, lecturerUserId);
	}

	@Override
	public List<RequirementReceptionResponse> listReceivedRequirements(Long lecturerUserId) {
		return requirementReceptionService.listReceivedRequirements(lecturerUserId);
	}

	@Override
	public List<LecturerClassResponse> listLecturerClasses(Long lecturerUserId) {
		return taskAssignmentService.listLecturerClasses(lecturerUserId);
	}

	@Override
	public List<AssignmentResponse> listLecturerAssignments(Long lecturerUserId, Long courseClassId,
			AssignmentStatus status) {
		return taskAssignmentService.listLecturerAssignments(lecturerUserId, courseClassId, status);
	}

	@Override
	public AssignmentResponse getLecturerAssignment(Long lecturerUserId, Long assignmentId) {
		return taskAssignmentService.getLecturerAssignment(lecturerUserId, assignmentId);
	}

	@Override
	public List<AssignmentResponse> listStudentAssignments(Long studentUserId) {
		return taskAssignmentService.listStudentAssignments(studentUserId);
	}

	@Override
	public List<AssignmentResponse> listEnterpriseAssignments(Long enterpriseUserId) {
		return taskAssignmentService.listEnterpriseAssignments(enterpriseUserId);
	}

	@Override
	public AssignmentResponse assignTask(Long lecturerUserId, AssignTaskRequest request) {
		return taskAssignmentService.assignTask(lecturerUserId, request);
	}

	@Override
	public AssignmentResponse updateAssignment(Long lecturerUserId, Long assignmentId,
			UpdateAssignmentRequest request) {
		return taskAssignmentService.updateAssignment(lecturerUserId, assignmentId, request);
	}

	@Override
	public AssignmentResponse cancelAssignment(Long lecturerUserId, Long assignmentId) {
		return taskAssignmentService.cancelAssignment(lecturerUserId, assignmentId);
	}

	@Override
	public StudentGroupResponse createGroup(Long studentUserId, CreateGroupRequest request) {
		return groupFormationService.createGroup(studentUserId, request);
	}

	@Override
	public StudentGroupResponse getGroupDetail(Long requesterUserId, Long groupId) {
		return groupFormationService.getGroupDetail(requesterUserId, groupId);
	}

	@Override
	public List<StudentGroupResponse> listMyGroups(Long studentUserId, Long assignmentId) {
		return groupFormationService.listMyGroups(studentUserId, assignmentId);
	}

	@Override
	public GroupInvitationResponse inviteMember(Long leaderUserId, Long groupId, InviteMemberRequest request) {
		return groupFormationService.inviteMember(leaderUserId, groupId, request);
	}

	@Override
	public List<GroupInvitationResponse> listMyPendingInvitations(Long studentUserId) {
		return groupFormationService.listMyPendingInvitations(studentUserId);
	}

	@Override
	public GroupInvitationResponse respondToInvitation(Long studentUserId, Long invitationId,
			RespondInvitationRequest request) {
		return groupFormationService.respondToInvitation(studentUserId, invitationId, request);
	}

	@Override
	public void leaveGroup(Long studentUserId, Long groupId) {
		groupFormationService.leaveGroup(studentUserId, groupId);
	}

	@Override
	public StudentGroupResponse transferLeader(Long leaderUserId, Long groupId, TransferLeaderRequest request) {
		return groupFormationService.transferLeader(leaderUserId, groupId, request);
	}

	@Override
	public StudentGroupResponse disbandGroup(Long leaderUserId, Long groupId) {
		return groupFormationService.disbandGroup(leaderUserId, groupId);
	}

	@Override
	public List<GroupMilestoneWorkspaceResponse> getGroupMilestones(Long requesterUserId, String requesterRoleCode,
			Long groupId) {
		return submissionProgressService.getGroupMilestones(requesterUserId, requesterRoleCode, groupId);
	}

	@Override
	public MilestoneProgressResponse updateMilestoneProgress(Long studentUserId, Long milestoneId,
			UpdateMilestoneProgressRequest request) {
		return submissionProgressService.updateMilestoneProgress(studentUserId, milestoneId, request);
	}

	@Override
	public SubmissionResponse submitDeliverable(Long studentUserId, Long milestoneId, SubmitDeliverableRequest request,
			String headerIdempotencyKey) {
		return submissionProgressService.submitDeliverable(studentUserId, milestoneId, request, headerIdempotencyKey);
	}

	@Override
	public DiscussionChannelResponse openOrGetChannel(Long requesterUserId, String requesterRoleCode,
			OpenChannelRequest request) {
		return discussionService.openOrGetChannel(requesterUserId, requesterRoleCode, request);
	}

	@Override
	public PageResponse<DiscussionCommentResponse> getChannelComments(Long requesterUserId, String requesterRoleCode,
			Long channelId, Long afterSequence, Pageable pageable) {
		return discussionService.getChannelComments(requesterUserId, requesterRoleCode, channelId, afterSequence,
				pageable);
	}

	@Override
	public DiscussionCommentResponse postComment(Long authorUserId, String authorRoleCode, Long channelId,
			PostCommentRequest request) {
		return discussionService.postComment(authorUserId, authorRoleCode, channelId, request);
	}

	@Override
	public DiscussionCommentResponse moderateComment(Long moderatorUserId, String moderatorRoleCode, Long commentId,
			ModerateCommentRequest request) {
		return discussionService.moderateComment(moderatorUserId, moderatorRoleCode, commentId, request);
	}

	@Override
	public AssignmentMilestoneResponse extendDeadline(Long lecturerUserId, Long milestoneId,
			ExtendMilestoneDeadlineRequest request) {
		return projectEvaluationService.extendDeadline(lecturerUserId, milestoneId, request);
	}

	@Override
	public ExportResult exportGrades(Long lecturerUserId, Long assignmentId, ExportFormat format) {
		return projectEvaluationService.exportGrades(lecturerUserId, assignmentId, format);
	}

	@Override
	public List<EnterpriseSubmissionResponse> getEnterpriseSubmissions(Long userId, Long milestoneId) {
		return submissionEvaluationService.getEnterpriseSubmissions(userId, milestoneId);
	}

	@Override
	public AcceptanceResponse saveAcceptance(Long userId, Long submissionId, SaveAcceptanceRequest request) {
		return submissionEvaluationService.saveAcceptance(userId, submissionId, request);
	}

	@Override
	public List<LecturerGroupResponse> getLecturerSubmissions(Long userId, Long milestoneId) {
		return submissionEvaluationService.getLecturerSubmissions(userId, milestoneId);
	}

	@Override
	public GradeResponse saveGrade(Long userId, Long submissionId, SaveGradeRequest request) {
		return submissionEvaluationService.saveGrade(userId, submissionId, request);
	}

	@Override
	public GradeResponse publishGrade(Long userId, Long evaluationId) {
		return submissionEvaluationService.publishGrade(userId, evaluationId);
	}

	@Override
	public List<MilestoneEvaluationResponse> getGroupEvaluations(Long userId, Long groupId) {
		return submissionEvaluationService.getGroupEvaluations(userId, groupId);
	}
}
