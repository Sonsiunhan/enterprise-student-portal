package com.ooad.portal.services.trainingsystem.internal;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.CourseClassSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.LecturerSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.StudentSnapshot;
import com.ooad.portal.services.trainingsystem.TrainingSystem;
import java.time.Instant;
import java.util.ArrayList;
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

	private static final int STUDENTS_PER_CLASS_261 = 60;

	private static final String[] LAST_NAMES = {"Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Huỳnh", "Phan", "Vũ", "Võ",
			"Đặng", "Bùi", "Đỗ", "Hồ", "Ngô", "Dương"};

	private static final String[] MIDDLE_NAMES = {"Văn", "Thị", "Minh", "Hoàng", "Đức", "Ngọc", "Quang", "Thu", "Gia",
			"Khánh", "Phương", "Thanh"};

	private static final String[] FIRST_NAMES = {"Anh", "Bảo", "Chi", "Dũng", "Duy", "Giang", "Hà", "Hải", "Hân",
			"Hiếu", "Huy", "Khang", "Khoa", "Kiệt", "Lan", "Linh", "Long", "Mai", "Nam", "Nga", "Nghĩa", "Nguyên",
			"Nhân", "Nhi", "Phúc", "Quân", "Quỳnh", "Sơn", "Tâm", "Thảo", "Thịnh", "Trang", "Trí", "Trung", "Tú",
			"Tùng", "Uyên", "Vân", "Việt", "Yến"};

	private static final List<String> AVAILABLE_SEMESTERS = List.of("2026-2027-HK1", "2025-2026-HK2", "2025-2026-HK1");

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
			"2026-2027-HK1", buildFullSemester261());

	private static SemesterDataset buildFullSemester261() {
		List<LecturerSnapshot> lecturers = List.of(
				new LecturerSnapshot("GV001", "lecturer@portal.local", "TS. Đặng Đức Hạnh", "0900000003",
						"Bộ môn Công nghệ Phần mềm", "TS."),
				new LecturerSnapshot("GV002", "lecturer.ooad@portal.local", "PGS.TS. Trần Minh Quân", "0900000102",
						"Bộ môn Công nghệ Phần mềm", "PGS.TS."),
				new LecturerSnapshot("GV003", "lecturer.web@portal.local", "TS. Lê Thị Thu Hà", "0900000103",
						"Bộ môn Hệ thống Thông tin", "TS."),
				new LecturerSnapshot("GV004", "lecturer.qa@portal.local", "ThS. Phạm Quốc Bảo", "0900000104",
						"Bộ môn Công nghệ Phần mềm", "ThS."),
				new LecturerSnapshot("GV005", "lecturer.ai@portal.local", "TS. Đỗ Hoàng Nam", "0900000105",
						"Bộ môn Khoa học Máy tính", "TS."));

		String[][] classSpecs = {
				{"INT3110-261-01", "INT3110", "Phân tích và Thiết kế hướng đối tượng", "GV001", "Công nghệ phần mềm",
						"K68"},
				{"INT2204-261-01", "INT2204", "Lập trình hướng đối tượng", "GV002", "Công nghệ phần mềm", "K69"},
				{"INT3306-261-01", "INT3306", "Phát triển ứng dụng Web", "GV003", "Hệ thống thông tin", "K68"},
				{"INT3117-261-01", "INT3117", "Kiểm thử và Đảm bảo chất lượng phần mềm", "GV004", "Kỹ thuật phần mềm",
						"K68"},
				{"INT3507-261-01", "INT3507", "Thực tập chuyên ngành Doanh nghiệp", "GV005", "Khoa học máy tính",
						"K68"}};

		List<StudentSnapshot> students = new ArrayList<>(classSpecs.length * STUDENTS_PER_CLASS_261);
		List<CourseClassSnapshot> classes = new ArrayList<>(classSpecs.length);

		int seq = 1;
		for (int c = 0; c < classSpecs.length; c++) {
			String[] spec = classSpecs[c];
			List<String> enrolledCodes = new ArrayList<>(STUDENTS_PER_CLASS_261);
			for (int i = 0; i < STUDENTS_PER_CLASS_261; i++) {
				String studentCode = String.format("2302%04d", seq);
				String email = String.format("sv%s@portal.local", studentCode);
				String phone = String.format("0911%06d", seq);
				String fullName = LAST_NAMES[(seq * 7 + c) % LAST_NAMES.length] + " "
						+ MIDDLE_NAMES[(seq * 5 + i) % MIDDLE_NAMES.length] + " "
						+ FIRST_NAMES[(seq * 3 + c * 7) % FIRST_NAMES.length];
				students.add(new StudentSnapshot(studentCode, email, fullName, phone, spec[4], spec[5]));
				enrolledCodes.add(studentCode);
				seq++;
			}
			classes.add(new CourseClassSnapshot(spec[0], spec[1], spec[2], "2026-2027-HK1", spec[3],
					"EXT-261-" + spec[0], List.copyOf(enrolledCodes)));
		}

		return new SemesterDataset(lecturers, List.copyOf(students), List.copyOf(classes));
	}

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
