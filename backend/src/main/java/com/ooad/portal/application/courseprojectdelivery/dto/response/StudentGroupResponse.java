package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.GroupInvitation;
import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import java.time.Instant;
import java.util.List;

/**
 * Response DTO describing a student project group, its active members, and
 * pending invitations (UC16).
 *
 * @author @Sonsiunhan
 */
public record StudentGroupResponse(Long id, Long assignmentId, String assignmentTitle, String classCode, String name,
		GroupStatus status, Long leaderUserId, String leaderName, int minGroupSize, int maxGroupSize,
		boolean groupLocked, int memberCount, List<GroupMemberResponse> members,
		List<GroupInvitationResponse> pendingInvitations, Instant createdAt) {

	public static StudentGroupResponse from(StudentGroup group, List<StudentGroupMember> members,
			List<GroupInvitation> pendingInvitations) {
		Assignment assignment = group.getAssignment();
		Long leaderId = group.getLeader().getUserId();
		List<GroupMemberResponse> memberResponses = members.stream().map(m -> GroupMemberResponse.from(m, leaderId))
				.toList();
		List<GroupInvitationResponse> invitationResponses = pendingInvitations.stream()
				.map(GroupInvitationResponse::from).toList();
		return new StudentGroupResponse(group.getId(), assignment.getId(), assignment.getTitle(),
				assignment.getCourseClass().getClassCode(), group.getName(), group.getStatus(), leaderId,
				group.getLeader().getUser().getFullName(), assignment.getMinGroupSize(), assignment.getMaxGroupSize(),
				assignment.isGroupLocked(), memberResponses.size(), memberResponses, invitationResponses,
				group.getCreatedAt());
	}
}
