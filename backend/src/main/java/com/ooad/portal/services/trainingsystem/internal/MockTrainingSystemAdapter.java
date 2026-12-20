package com.ooad.portal.services.trainingsystem.internal;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.CourseClassSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.LecturerSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.StudentSnapshot;
import com.ooad.portal.services.trainingsystem.TrainingSystem;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Read-only mock {@link TrainingSystem} adapter providing deterministic sample
 * semesters (lecturers, students, and course classes) for development, demo,
 * and integration testing (UC19).
 *
 * @author @Sonsiunhan
 */
@Component
class MockTrainingSystemAdapter implements TrainingSystem {

	private static final List<String> AVAILABLE_SEMESTERS = List.of("2025-2026-HK1", "2025-2026-HK2", "2026-2027-HK1");

	private static final Map<String, SemesterDataset> DATASETS = Map.of("2025-2026-HK1",
			new SemesterDataset(
					List.of(new LecturerSnapshot("GV001", "lecturer@portal.local", "TS. Nguyễn Giảng Viên",
							"0900000003", "Khoa Công nghệ Thông tin", "TS."),
							new LecturerSnapshot("GV002", "lecturer.ooad@portal.local", "PGS.TS. Trần Minh Quân",
									"0900000102", "Bộ môn Công nghệ Phần mềm", "PGS.TS.")),
					List.of(new StudentSnapshot("SV001", "student@portal.local", "Nguyễn Sinh Viên", "0900000004",
							"Công nghệ phần mềm", "K69"),
							new StudentSnapshot("SV002", "sv002@portal.local", "Lê Hoàng Nam", "0900000202",
									"Công nghệ phần mềm", "K69"),
							new StudentSnapshot("SV003", "sv003@portal.local", "Phạm Thu Hà", "0900000203",
									"Khoa học máy tính", "K69")),
					List.of(new CourseClassSnapshot("IT3100-251-01", "IT3100", "Lập trình hướng đối tượng",
							"2025-2026-HK1", "GV001", "EXT-251-IT3100-01", List.of("SV001", "SV002")),
							new CourseClassSnapshot("IT4082-251-01", "IT4082", "Phân tích và Thiết kế hướng đối tượng",
									"2025-2026-HK1", "GV002", "EXT-251-IT4082-01", List.of("SV002", "SV003")))),
			"2025-2026-HK2",
			new SemesterDataset(
					List.of(new LecturerSnapshot("GV001", "lecturer@portal.local", "TS. Nguyễn Giảng Viên",
							"0900000003", "Khoa Công nghệ Thông tin", "TS."),
							new LecturerSnapshot("GV003", "lecturer.web@portal.local", "ThS. Vũ Đức Anh", "0900000103",
									"Khoa Công nghệ Thông tin", "ThS.")),
					List.of(new StudentSnapshot("SV001", "student@portal.local", "Nguyễn Sinh Viên", "0900000004",
							"Công nghệ phần mềm", "K69"),
							new StudentSnapshot("SV002", "sv002@portal.local", "Lê Hoàng Nam", "0900000202",
									"Công nghệ phần mềm", "K69"),
							new StudentSnapshot("SV004", "sv004@portal.local", "Đỗ Minh Khôi", "0900000204",
									"Hệ thống thông tin", "K69"),
							new StudentSnapshot("SV005", "sv005@portal.local", "Ngô Lan Anh", "0900000205",
									"Công nghệ phần mềm", "K69")),
					List.of(new CourseClassSnapshot("IT3100-252-01", "IT3100", "Dự án công nghệ phần mềm",
							"2025-2026-HK2", "GV001", "EXT-252-IT3100-01", List.of("SV001", "SV002", "SV004")),
							new CourseClassSnapshot("IT4409-252-01", "IT4409", "Công nghệ Web và dịch vụ trực tuyến",
									"2025-2026-HK2", "GV003", "EXT-252-IT4409-01", List.of("SV004", "SV005")))),
			"2026-2027-HK1",
			new SemesterDataset(
					List.of(new LecturerSnapshot("GV002", "lecturer.ooad@portal.local", "PGS.TS. Trần Minh Quân",
							"0900000102", "Bộ môn Công nghệ Phần mềm", "PGS.TS.")),
					List.of(new StudentSnapshot("SV003", "sv003@portal.local", "Phạm Thu Hà", "0900000203",
							"Khoa học máy tính", "K69"),
							new StudentSnapshot("SV004", "sv004@portal.local", "Đỗ Minh Khôi", "0900000204",
									"Hệ thống thông tin", "K69")),
					List.of(new CourseClassSnapshot("IT4991-261-01", "IT4991", "Thực tập doanh nghiệp", "2026-2027-HK1",
							"GV002", "EXT-261-IT4991-01", List.of("SV003", "SV004")))));

	@Override
	public AcademicSnapshot fetchSemesterSnapshot(String semester) {
		if (semester == null || semester.isBlank()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mã học kỳ không được để trống");
		}
		String normalized = semester.trim();
		SemesterDataset dataset = DATASETS.get(normalized);
		if (dataset == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND,
					"Không tìm thấy dữ liệu học kỳ '" + normalized + "' từ Hệ thống đào tạo");
		}
		String snapshotId = "SNAP-" + normalized + "-" + UUID.randomUUID().toString().substring(0, 8);
		return new AcademicSnapshot(snapshotId, normalized, Instant.now(), dataset.lecturers(), dataset.students(),
				dataset.courseClasses());
	}

	@Override
	public List<String> listAvailableSemesters() {
		return AVAILABLE_SEMESTERS;
	}

	private record SemesterDataset(List<LecturerSnapshot> lecturers, List<StudentSnapshot> students,
			List<CourseClassSnapshot> courseClasses) {
	}
}
