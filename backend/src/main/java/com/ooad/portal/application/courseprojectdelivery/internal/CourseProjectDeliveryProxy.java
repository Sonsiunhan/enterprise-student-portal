package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignTaskRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.CreateGroupRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.InviteMemberRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.RespondInvitationRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.TransferLeaderRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateAssignmentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupInvitationResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerClassResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.RequirementReceptionResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.StudentGroupResponse;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Thin package-private Subsystem Proxy (Facade + Delegation) implementing
 * {@link ICourseDelivery} for {@code Application.CourseProjectDelivery} ([7]
 * §2.3, UC12, UC13, UC16).
 *
 * @author Hieu
 * @author @Sonsiunhan
 */
@Service
class CourseProjectDeliveryProxy implements ICourseDelivery {

	private final RequirementReceptionService requirementReceptionService;
	private final TaskAssignmentService taskAssignmentService;
	private final GroupFormationService groupFormationService;

	CourseProjectDeliveryProxy(RequirementReceptionService requirementReceptionService,
			TaskAssignmentService taskAssignmentService, GroupFormationService groupFormationService) {
		this.requirementReceptionService = requirementReceptionService;
		this.taskAssignmentService = taskAssignmentService;
		this.groupFormationService = groupFormationService;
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
}
