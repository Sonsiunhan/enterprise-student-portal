package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.classandgroup.CourseClass;

/**
 * Response DTO describing a course class taught by the authenticated lecturer
 * (UC13).
 *
 * @author @Sonsiunhan
 */
public record LecturerClassResponse(Long id, String classCode, String courseCode, String courseName, String semester,
		int studentCount, long activeAssignmentCount) {

	public static LecturerClassResponse from(CourseClass courseClass, long activeAssignmentCount) {
		return new LecturerClassResponse(courseClass.getId(), courseClass.getClassCode(), courseClass.getCourseCode(),
				courseClass.getCourseName(), courseClass.getSemester(), courseClass.getStudents().size(),
				activeAssignmentCount);
	}
}
