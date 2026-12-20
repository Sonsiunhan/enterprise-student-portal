package com.ooad.portal.application.accountmanagement.dto.response;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Administrator;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import java.time.Instant;

/**
 * Immutable API response representing the current authenticated user's profile
 * across all four roles without exposing {@code passwordHash} (UC03).
 *
 * @author Hieu
 */
public record UserProfileResponse(Long userId, String email, String fullName, String phone, String role,
		AccountStatus status, String studentCode, String major, String cohort, String lecturerCode,
		String academicTitle, String adminCode, String department, String companyName, String taxCode,
		String representativeName, String website, String description, EnterpriseVerificationStatus verificationStatus,
		Instant createdAt, Instant updatedAt) {

	public static UserProfileResponse from(User user, String roleCode, Student student, Lecturer lecturer,
			Enterprise enterprise, Administrator administrator) {
		String department = lecturer != null
				? lecturer.getDepartment()
				: (administrator != null ? administrator.getDepartment() : null);
		return new UserProfileResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(), roleCode,
				user.getStatus(), student != null ? student.getStudentCode() : null,
				student != null ? student.getMajor() : null, student != null ? student.getCohort() : null,
				lecturer != null ? lecturer.getLecturerCode() : null,
				lecturer != null ? lecturer.getAcademicTitle() : null,
				administrator != null ? administrator.getAdminCode() : null, department,
				enterprise != null ? enterprise.getCompanyName() : null,
				enterprise != null ? enterprise.getTaxCode() : null,
				enterprise != null ? enterprise.getRepresentativeName() : null,
				enterprise != null ? enterprise.getWebsite() : null,
				enterprise != null ? enterprise.getDescription() : null,
				enterprise != null ? enterprise.getVerificationStatus() : null, user.getCreatedAt(),
				user.getUpdatedAt());
	}
}
