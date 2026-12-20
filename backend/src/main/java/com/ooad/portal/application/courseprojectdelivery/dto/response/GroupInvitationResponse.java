package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.GroupInvitation;
import com.ooad.portal.domain.classandgroup.InvitationStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import java.time.Instant;

/**
 * Response DTO describing an expiring group invitation (UC16).
 *
 * @author @Sonsiunhan
 */
public record GroupInvitationResponse(Long id, Long groupId, String groupName, Long assignmentId,
		String assignmentTitle, String classCode, Long invitedStudentId, String invitedStudentName,
		String invitedStudentCode, Long invitedByUserId, String invitedByName, InvitationStatus status,
		Instant expiresAt, Instant respondedAt, Instant createdAt) {

	public static GroupInvitationResponse from(GroupInvitation invitation) {
		StudentGroup group = invitation.getGroup();
		Assignment assignment = group.getAssignment();
		Student invited = invitation.getInvitedStudent();
		Student inviter = invitation.getInvitedBy();
		return new GroupInvitationResponse(invitation.getId(), group.getId(), group.getName(), assignment.getId(),
				assignment.getTitle(), assignment.getCourseClass().getClassCode(), invited.getUserId(),
				invited.getUser().getFullName(), invited.getStudentCode(), inviter.getUserId(),
				inviter.getUser().getFullName(), invitation.getStatus(), invitation.getExpiresAt(),
				invitation.getRespondedAt(), invitation.getCreatedAt());
	}
}
