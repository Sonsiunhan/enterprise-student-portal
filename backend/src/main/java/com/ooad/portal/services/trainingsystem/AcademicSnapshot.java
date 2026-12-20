package com.ooad.portal.services.trainingsystem;

import java.time.Instant;
import java.util.List;

/**
 * Immutable candidate snapshot fetched from the external read-only
 * {@link TrainingSystem} for a target academic semester prior to validation and
 * atomic publication (UC19, [7]).
 *
 * @author @Sonsiunhan
 */
public record AcademicSnapshot(String snapshotId, String semester, Instant fetchedAt, List<LecturerSnapshot> lecturers,
		List<StudentSnapshot> students, List<CourseClassSnapshot> courseClasses) {

	public AcademicSnapshot {
		lecturers = lecturers == null ? List.of() : List.copyOf(lecturers);
		students = students == null ? List.of() : List.copyOf(students);
		courseClasses = courseClasses == null ? List.of() : List.copyOf(courseClasses);
	}

	/**
	 * Read-only lecturer record inside an {@link AcademicSnapshot}.
	 *
	 * @author @Sonsiunhan
	 */
	public record LecturerSnapshot(String lecturerCode, String email, String fullName, String phone, String department,
			String academicTitle) {
	}

	/**
	 * Read-only student record inside an {@link AcademicSnapshot}.
	 *
	 * @author @Sonsiunhan
	 */
	public record StudentSnapshot(String studentCode, String email, String fullName, String phone, String major,
			String cohort) {
	}

	/**
	 * Read-only course class record and its enrolled student codes inside an
	 * {@link AcademicSnapshot}.
	 *
	 * @author @Sonsiunhan
	 */
	public record CourseClassSnapshot(String classCode, String courseCode, String courseName, String semester,
			String lecturerCode, String externalId, List<String> studentCodes) {

		public CourseClassSnapshot {
			studentCodes = studentCodes == null ? List.of() : List.copyOf(studentCodes);
		}
	}
}
