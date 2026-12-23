package com.ooad.portal.services.academicintegration.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ooad.portal.common.audit.AuditEventCommand;
import com.ooad.portal.common.audit.AuditEventPublisher;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.services.academicintegration.dto.response.SyncResult;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.CourseClassSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.LecturerSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.StudentSnapshot;
import com.ooad.portal.services.trainingsystem.TrainingSystem;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Unit tests for {@link AcademicDataSyncService} verifying atomic pre-commit
 * rejection and upsert counters (SON-15, UC19).
 *
 * @author @Sonsiunhan
 */
class AcademicDataSyncServiceTests {

	private TrainingSystem trainingSystem;
	private RoleRepository roleRepository;
	private UserRepository userRepository;
	private LecturerRepository lecturerRepository;
	private StudentRepository studentRepository;
	private CourseClassRepository courseClassRepository;
	private PasswordEncoder passwordEncoder;
	private AuditEventPublisher auditLogger;
	private AcademicDataSyncService service;

	@BeforeEach
	void setUp() {
		trainingSystem = mock(TrainingSystem.class);
		roleRepository = mock(RoleRepository.class);
		userRepository = mock(UserRepository.class);
		lecturerRepository = mock(LecturerRepository.class);
		studentRepository = mock(StudentRepository.class);
		courseClassRepository = mock(CourseClassRepository.class);
		passwordEncoder = mock(PasswordEncoder.class);
		auditLogger = mock(AuditEventPublisher.class);
		service = new AcademicDataSyncService(trainingSystem, new AcademicSnapshotValidator(), roleRepository,
				userRepository, lecturerRepository, studentRepository, courseClassRepository, passwordEncoder,
				auditLogger);
	}

	@Test
	void invalidCandidateSnapshotNeverTouchesDatabase() {
		AcademicSnapshot invalid = new AcademicSnapshot("SNAP-BAD", "2025-2026-HK1", Instant.now(), List.of(),
				List.of(), List.of(new CourseClassSnapshot("IT3100-01", "IT3100", "OOAD", "2025-2026-HK1", "MISSING_GV",
						"EXT", List.of())));
		when(trainingSystem.fetchSemesterSnapshot("2025-2026-HK1")).thenReturn(invalid);

		assertThatThrownBy(() -> service.syncAcademicData("2025-2026-HK1", 1L, "127.0.0.1"))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);

		verifyNoInteractions(roleRepository, userRepository, lecturerRepository, studentRepository,
				courseClassRepository, auditLogger);
		assertThat(service.getRecentSyncHistory()).isEmpty();
	}

	@Test
	void validSnapshotCountsCreatedAndUpdatedRecordsAccurately() {
		Role lecturerRole = new Role("LECTURER", "Giảng viên", "Lecturer role");
		Role studentRole = new Role("STUDENT", "Sinh viên", "Student role");
		User existingLectUser = new User("gv1@portal.local", "hash", "Old Name", "0900", AccountStatus.ACTIVE,
				lecturerRole);
		Lecturer existingLecturer = new Lecturer(existingLectUser, "GV001", "Old Dept", "ThS.");
		CourseClass existingClass = new CourseClass("IT3100-01", "IT3100", "Old Course", "2025-2026-HK1",
				existingLecturer, "EXT-OLD");

		AcademicSnapshot snapshot = new AcademicSnapshot("SNAP-OK", "2025-2026-HK1", Instant.now(),
				List.of(new LecturerSnapshot("GV001", "gv1@portal.local", "New Name", "0901", "CNTT", "TS."),
						new LecturerSnapshot("GV002", "gv2@portal.local", "GV Hai", "0902", "CNTT", "TS.")),
				List.of(new StudentSnapshot("SV001", "sv1@portal.local", "SV Mot", "0903", "SE", "K69")),
				List.of(new CourseClassSnapshot("IT3100-01", "IT3100", "OOAD Updated", "2025-2026-HK1", "GV001",
						"EXT-1", List.of("SV001")),
						new CourseClassSnapshot("IT4082-01", "IT4082", "New Course", "2025-2026-HK1", "GV002", "EXT-2",
								List.of("SV001"))));

		when(trainingSystem.fetchSemesterSnapshot("2025-2026-HK1")).thenReturn(snapshot);
		when(roleRepository.findByCode("LECTURER")).thenReturn(Optional.of(lecturerRole));
		when(roleRepository.findByCode("STUDENT")).thenReturn(Optional.of(studentRole));
		when(passwordEncoder.encode(any())).thenReturn("encoded-hash");
		when(lecturerRepository.findByLecturerCode("GV001")).thenReturn(Optional.of(existingLecturer));
		when(lecturerRepository.findByLecturerCode("GV002")).thenReturn(Optional.empty());
		when(studentRepository.findByStudentCode("SV001")).thenReturn(Optional.empty());
		when(userRepository.findByEmailIgnoreCase(any())).thenReturn(Optional.empty());
		when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
		when(lecturerRepository.save(any(Lecturer.class))).thenAnswer(inv -> inv.getArgument(0));
		when(studentRepository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));
		when(courseClassRepository.findByClassCode("IT3100-01")).thenReturn(Optional.of(existingClass));
		when(courseClassRepository.findByClassCode("IT4082-01")).thenReturn(Optional.empty());
		when(courseClassRepository.save(any(CourseClass.class))).thenAnswer(inv -> inv.getArgument(0));

		SyncResult result = service.syncAcademicData("2025-2026-HK1", 1L, "127.0.0.1");

		assertThat(result.semester()).isEqualTo("2025-2026-HK1");
		assertThat(result.lecturersCreated()).isEqualTo(1);
		assertThat(result.lecturersUpdated()).isEqualTo(1);
		assertThat(result.studentsCreated()).isEqualTo(1);
		assertThat(result.studentsUpdated()).isEqualTo(0);
		assertThat(result.classesCreated()).isEqualTo(1);
		assertThat(result.classesUpdated()).isEqualTo(1);
		assertThat(result.enrollmentsAdded()).isEqualTo(2);
		assertThat(result.status()).isEqualTo("SUCCESS");
		assertThat(existingClass.getCourseName()).isEqualTo("OOAD Updated");
		assertThat(service.getRecentSyncHistory()).hasSize(1);
		verify(auditLogger).recordAsync(any(AuditEventCommand.class));
	}
}
