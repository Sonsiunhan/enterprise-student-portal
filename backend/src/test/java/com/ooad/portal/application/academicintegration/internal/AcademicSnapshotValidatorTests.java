package com.ooad.portal.application.academicintegration.internal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.CourseClassSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.LecturerSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.StudentSnapshot;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link AcademicSnapshotValidator} (SON-15, UC19).
 *
 * @author @Sonsiunhan
 */
class AcademicSnapshotValidatorTests {

	private final AcademicSnapshotValidator validator = new AcademicSnapshotValidator();

	@Test
	void acceptsValidCompleteSnapshot() {
		AcademicSnapshot valid = new AcademicSnapshot("SNAP-1", "2025-2026-HK1", Instant.now(),
				List.of(new LecturerSnapshot("GV001", "gv1@portal.local", "TS. A", "0901", "CNTT", "TS.")),
				List.of(new StudentSnapshot("SV001", "sv1@portal.local", "SV A", "0902", "SE", "K69")),
				List.of(new CourseClassSnapshot("IT3100-01", "IT3100", "OOAD", "2025-2026-HK1", "GV001", "EXT-1",
						List.of("SV001"))));

		assertThatCode(() -> validator.validate("2025-2026-HK1", valid)).doesNotThrowAnyException();
	}

	@Test
	void rejectsDuplicateClassCode() {
		AcademicSnapshot duplicateClass = new AcademicSnapshot("SNAP-2", "2025-2026-HK1", Instant.now(),
				List.of(new LecturerSnapshot("GV001", "gv1@portal.local", "TS. A", "0901", "CNTT", "TS.")), List.of(),
				List.of(new CourseClassSnapshot("IT3100-01", "IT3100", "OOAD", "2025-2026-HK1", "GV001", "EXT-1",
						List.of()),
						new CourseClassSnapshot("it3100-01", "IT3100", "OOAD 2", "2025-2026-HK1", "GV001", "EXT-2",
								List.of())));

		assertThatThrownBy(() -> validator.validate("2025-2026-HK1", duplicateClass))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void rejectsClassReferencingUnknownLecturer() {
		AcademicSnapshot brokenRef = new AcademicSnapshot("SNAP-3", "2025-2026-HK1", Instant.now(),
				List.of(new LecturerSnapshot("GV001", "gv1@portal.local", "TS. A", "0901", "CNTT", "TS.")), List.of(),
				List.of(new CourseClassSnapshot("IT3100-01", "IT3100", "OOAD", "2025-2026-HK1", "GV999", "EXT-1",
						List.of())));

		assertThatThrownBy(() -> validator.validate("2025-2026-HK1", brokenRef)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void rejectsClassReferencingUnknownStudent() {
		AcademicSnapshot brokenStudent = new AcademicSnapshot("SNAP-4", "2025-2026-HK1", Instant.now(),
				List.of(new LecturerSnapshot("GV001", "gv1@portal.local", "TS. A", "0901", "CNTT", "TS.")),
				List.of(new StudentSnapshot("SV001", "sv1@portal.local", "SV A", "0902", "SE", "K69")),
				List.of(new CourseClassSnapshot("IT3100-01", "IT3100", "OOAD", "2025-2026-HK1", "GV001", "EXT-1",
						List.of("SV001", "SV999"))));

		assertThatThrownBy(() -> validator.validate("2025-2026-HK1", brokenStudent))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void rejectsEmptyCourseClassList() {
		AcademicSnapshot emptyClasses = new AcademicSnapshot("SNAP-5", "2025-2026-HK1", Instant.now(), List.of(),
				List.of(), List.of());

		assertThatThrownBy(() -> validator.validate("2025-2026-HK1", emptyClasses))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
	}
}
