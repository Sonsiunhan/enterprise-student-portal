package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import java.time.Instant;

/**
 * Response DTO describing a student member inside a project group (UC16).
 *
 * @author @Sonsiunhan
 */
public record GroupMemberResponse(Long studentUserId, String studentCode, String fullName, String email, boolean leader,
		Instant joinedAt) {

	public static GroupMemberResponse from(StudentGroupMember member, Long leaderUserId) {
		Student student = member.getStudent();
		return new GroupMemberResponse(student.getUserId(), student.getStudentCode(), student.getUser().getFullName(),
				student.getUser().getEmail(), student.getUserId().equals(leaderUserId), member.getJoinedAt());
	}
}
