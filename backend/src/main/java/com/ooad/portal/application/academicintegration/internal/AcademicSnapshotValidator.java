package com.ooad.portal.application.academicintegration.internal;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.CourseClassSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.LecturerSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.StudentSnapshot;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Validates an entire candidate {@link AcademicSnapshot} in memory before any
 * database mutation occurs so invalid batches are rejected atomically (UC19).
 *
 * @author @Sonsiunhan
 */
@Component
class AcademicSnapshotValidator {

	/**
	 * Verifies structural completeness, uniqueness, and referential integrity of
	 * the candidate snapshot.
	 *
	 * @author @Sonsiunhan
	 */
	void validate(String requestedSemester, AcademicSnapshot snapshot) {
		if (snapshot == null) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Dữ liệu đồng bộ (AcademicSnapshot) không được rỗng");
		}
		if (isBlank(snapshot.semester()) || !snapshot.semester().trim().equals(requestedSemester)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Học kỳ trong dữ liệu đồng bộ không khớp học kỳ được yêu cầu");
		}
		if (snapshot.courseClasses().isEmpty()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Đợt đồng bộ không có lớp học phần nào hợp lệ");
		}

		Set<String> lecturerCodes = new HashSet<>();
		Set<String> emails = new HashSet<>();
		for (LecturerSnapshot lecturer : snapshot.lecturers()) {
			if (lecturer == null || isBlank(lecturer.lecturerCode()) || isBlank(lecturer.fullName())
					|| !isValidEmail(lecturer.email())) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Thông tin giảng viên trong bản chụp không đầy đủ hoặc email không hợp lệ");
			}
			String codeKey = normalizeCode(lecturer.lecturerCode());
			if (!lecturerCodes.add(codeKey)) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Trùng mã giảng viên trong đợt đồng bộ: " + lecturer.lecturerCode());
			}
			String emailKey = normalizeEmail(lecturer.email());
			if (!emails.add(emailKey)) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Trùng email trong đợt đồng bộ: " + lecturer.email());
			}
		}

		Set<String> studentCodes = new HashSet<>();
		for (StudentSnapshot student : snapshot.students()) {
			if (student == null || isBlank(student.studentCode()) || isBlank(student.fullName())
					|| !isValidEmail(student.email())) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Thông tin sinh viên trong bản chụp không đầy đủ hoặc email không hợp lệ");
			}
			String codeKey = normalizeCode(student.studentCode());
			if (!studentCodes.add(codeKey)) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Trùng mã sinh viên trong đợt đồng bộ: " + student.studentCode());
			}
			String emailKey = normalizeEmail(student.email());
			if (!emails.add(emailKey)) {
				throw new BusinessException(ErrorCode.BAD_REQUEST, "Trùng email trong đợt đồng bộ: " + student.email());
			}
		}

		Set<String> classCodes = new HashSet<>();
		for (CourseClassSnapshot courseClass : snapshot.courseClasses()) {
			if (courseClass == null || isBlank(courseClass.classCode()) || isBlank(courseClass.courseCode())
					|| isBlank(courseClass.courseName()) || isBlank(courseClass.semester())
					|| isBlank(courseClass.lecturerCode())) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Thông tin lớp học phần trong bản chụp không đầy đủ");
			}
			String classKey = normalizeCode(courseClass.classCode());
			if (!classCodes.add(classKey)) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Trùng mã lớp học phần trong đợt đồng bộ: " + courseClass.classCode());
			}
			if (!lecturerCodes.contains(normalizeCode(courseClass.lecturerCode()))) {
				throw new BusinessException(ErrorCode.BAD_REQUEST, "Lớp " + courseClass.classCode()
						+ " tham chiếu giảng viên không tồn tại trong đợt đồng bộ: " + courseClass.lecturerCode());
			}
			for (String studentCode : courseClass.studentCodes()) {
				if (isBlank(studentCode) || !studentCodes.contains(normalizeCode(studentCode))) {
					throw new BusinessException(ErrorCode.BAD_REQUEST, "Lớp " + courseClass.classCode()
							+ " tham chiếu sinh viên không tồn tại trong đợt đồng bộ: " + studentCode);
				}
			}
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private boolean isValidEmail(String email) {
		if (isBlank(email)) {
			return false;
		}
		String trimmed = email.trim();
		int atIndex = trimmed.indexOf('@');
		return atIndex > 0 && atIndex < trimmed.length() - 1;
	}

	private String normalizeCode(String code) {
		return code.trim().toUpperCase(Locale.ROOT);
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
