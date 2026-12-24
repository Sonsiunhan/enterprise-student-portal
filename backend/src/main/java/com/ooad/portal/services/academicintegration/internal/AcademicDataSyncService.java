package com.ooad.portal.services.academicintegration.internal;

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
import com.ooad.portal.persistence.repository.services.AcademicSyncHistoryRepository;
import com.ooad.portal.services.academicintegration.AcademicSyncHistoryRecord;
import com.ooad.portal.services.academicintegration.dto.response.SyncResult;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.CourseClassSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.LecturerSnapshot;
import com.ooad.portal.services.trainingsystem.AcademicSnapshot.StudentSnapshot;
import com.ooad.portal.services.trainingsystem.TrainingSystem;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Atomic non-destructive synchronization engine loading candidate
 * {@link AcademicSnapshot} batches from {@link TrainingSystem}, validating all
 * records prior to persistence, and rolling back completely on error so
 * existing assignments and student groups are never lost (UC19).
 *
 * @author @Sonsiunhan
 */
@Service
class AcademicDataSyncService {

	private static final int MAX_HISTORY_ENTRIES = 50;
	private static final String DEFAULT_SYNCED_PASSWORD = "Portal@123";

	private final TrainingSystem trainingSystem;
	private final AcademicSnapshotValidator snapshotValidator;
	private final RoleRepository roleRepository;
	private final UserRepository userRepository;
	private final LecturerRepository lecturerRepository;
	private final StudentRepository studentRepository;
	private final CourseClassRepository courseClassRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuditEventPublisher auditLogger;
	private final AcademicSyncHistoryRepository syncHistoryRepository;

	private final Deque<SyncResult> fallbackRecentHistory = new ArrayDeque<>();

	@Autowired
	AcademicDataSyncService(TrainingSystem trainingSystem, AcademicSnapshotValidator snapshotValidator,
			RoleRepository roleRepository, UserRepository userRepository, LecturerRepository lecturerRepository,
			StudentRepository studentRepository, CourseClassRepository courseClassRepository,
			PasswordEncoder passwordEncoder, AuditEventPublisher auditLogger,
			AcademicSyncHistoryRepository syncHistoryRepository) {
		this.trainingSystem = trainingSystem;
		this.snapshotValidator = snapshotValidator;
		this.roleRepository = roleRepository;
		this.userRepository = userRepository;
		this.lecturerRepository = lecturerRepository;
		this.studentRepository = studentRepository;
		this.courseClassRepository = courseClassRepository;
		this.passwordEncoder = passwordEncoder;
		this.auditLogger = auditLogger;
		this.syncHistoryRepository = syncHistoryRepository;
	}

	AcademicDataSyncService(TrainingSystem trainingSystem, AcademicSnapshotValidator snapshotValidator,
			RoleRepository roleRepository, UserRepository userRepository, LecturerRepository lecturerRepository,
			StudentRepository studentRepository, CourseClassRepository courseClassRepository,
			PasswordEncoder passwordEncoder, AuditEventPublisher auditLogger) {
		this(trainingSystem, snapshotValidator, roleRepository, userRepository, lecturerRepository, studentRepository,
				courseClassRepository, passwordEncoder, auditLogger, null);
	}

	/**
	 * Synchronizes a semester snapshot atomically. Any validation or persistence
	 * error rolls back the entire transaction and preserves previously synced data.
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	SyncResult syncAcademicData(String semester, Long actorUserId, String sourceIp) {
		if (semester == null || semester.isBlank()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mã học kỳ đồng bộ không được để trống");
		}
		String trimmedSemester = semester.trim();
		AcademicSnapshot candidate = trainingSystem.fetchSemesterSnapshot(trimmedSemester);
		snapshotValidator.validate(trimmedSemester, candidate);

		Role lecturerRole = roleRepository.findByCode("LECTURER")
				.orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "Thiếu vai trò LECTURER"));
		Role studentRole = roleRepository.findByCode("STUDENT")
				.orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "Thiếu vai trò STUDENT"));

		String[] cachedDefaultHash = {null};
		java.util.function.Supplier<String> defaultHash = () -> {
			if (cachedDefaultHash[0] == null) {
				cachedDefaultHash[0] = passwordEncoder.encode(DEFAULT_SYNCED_PASSWORD);
			}
			return cachedDefaultHash[0];
		};

		int lecturersCreated = 0;
		int lecturersUpdated = 0;
		Map<String, Lecturer> lecturerByCode = new HashMap<>();
		for (LecturerSnapshot snap : candidate.lecturers()) {
			String code = snap.lecturerCode().trim();
			Optional<Lecturer> existingOpt = lecturerRepository.findByLecturerCode(code);
			Lecturer lecturer;
			if (existingOpt.isPresent()) {
				lecturer = existingOpt.get();
				lecturer.updateDetails(snap.department(), snap.academicTitle());
				if (lecturer.getUser() != null) {
					lecturer.getUser().updateProfile(snap.fullName(), snap.phone());
				}
				lecturer = lecturerRepository.save(lecturer);
				lecturersUpdated++;
			} else {
				User user = userRepository.findByEmailIgnoreCase(snap.email().trim())
						.orElseGet(() -> userRepository
								.save(new User(snap.email().trim().toLowerCase(Locale.ROOT), defaultHash.get(),
										snap.fullName().trim(), snap.phone(), AccountStatus.ACTIVE, lecturerRole)));
				lecturer = lecturerRepository.save(new Lecturer(user, code, snap.department(), snap.academicTitle()));
				lecturersCreated++;
			}
			lecturerByCode.put(code.toUpperCase(Locale.ROOT), lecturer);
		}

		int studentsCreated = 0;
		int studentsUpdated = 0;
		Map<String, Student> studentByCode = new HashMap<>();
		for (StudentSnapshot snap : candidate.students()) {
			String code = snap.studentCode().trim();
			Optional<Student> existingOpt = studentRepository.findByStudentCode(code);
			Student student;
			if (existingOpt.isPresent()) {
				student = existingOpt.get();
				student.updateAcademicInfo(snap.major(), snap.cohort());
				if (student.getUser() != null) {
					student.getUser().updateProfile(snap.fullName(), snap.phone());
				}
				student = studentRepository.save(student);
				studentsUpdated++;
			} else {
				User user = userRepository.findByEmailIgnoreCase(snap.email().trim())
						.orElseGet(() -> userRepository
								.save(new User(snap.email().trim().toLowerCase(Locale.ROOT), defaultHash.get(),
										snap.fullName().trim(), snap.phone(), AccountStatus.ACTIVE, studentRole)));
				student = studentRepository.save(new Student(user, code, snap.major(), snap.cohort()));
				studentsCreated++;
			}
			studentByCode.put(code.toUpperCase(Locale.ROOT), student);
		}

		int classesCreated = 0;
		int classesUpdated = 0;
		int enrollmentsAdded = 0;
		for (CourseClassSnapshot snap : candidate.courseClasses()) {
			String classCode = snap.classCode().trim();
			Lecturer lecturer = lecturerByCode.get(snap.lecturerCode().trim().toUpperCase(Locale.ROOT));
			Optional<CourseClass> existingOpt = courseClassRepository.findByClassCode(classCode);
			CourseClass courseClass;
			if (existingOpt.isPresent()) {
				courseClass = existingOpt.get();
				courseClass.updateSyncedInfo(snap.courseCode().trim(), snap.courseName().trim(), snap.semester().trim(),
						lecturer, snap.externalId());
				classesUpdated++;
			} else {
				courseClass = new CourseClass(classCode, snap.courseCode().trim(), snap.courseName().trim(),
						snap.semester().trim(), lecturer, snap.externalId());
				classesCreated++;
			}

			for (String studentCode : snap.studentCodes()) {
				Student student = studentByCode.get(studentCode.trim().toUpperCase(Locale.ROOT));
				if (student != null && !courseClass.getStudents().contains(student)) {
					courseClass.enrollStudent(student);
					enrollmentsAdded++;
				}
			}
			courseClassRepository.save(courseClass);
		}

		SyncResult result = new SyncResult(trimmedSemester, candidate.snapshotId(), Instant.now(), lecturersCreated,
				lecturersUpdated, studentsCreated, studentsUpdated, classesCreated, classesUpdated, enrollmentsAdded,
				"SUCCESS");

		if (syncHistoryRepository != null) {
			syncHistoryRepository.save(new AcademicSyncHistoryRecord(UUID.randomUUID().toString(), result));
		}

		publishPostCommitEffects(result, actorUserId, sourceIp);
		return result;
	}

	List<String> listAvailableSemesters() {
		return trainingSystem.listAvailableSemesters();
	}

	@Transactional(readOnly = true)
	List<SyncResult> getRecentSyncHistory() {
		if (syncHistoryRepository != null) {
			return syncHistoryRepository.findTop50ByOrderBySyncedAtDesc().stream()
					.map(AcademicSyncHistoryRecord::toSyncResult).toList();
		}
		synchronized (fallbackRecentHistory) {
			return List.copyOf(fallbackRecentHistory);
		}
	}

	private void publishPostCommitEffects(SyncResult result, Long actorUserId, String sourceIp) {
		Runnable onCommit = () -> {
			if (syncHistoryRepository == null) {
				synchronized (fallbackRecentHistory) {
					fallbackRecentHistory.addFirst(result);
					while (fallbackRecentHistory.size() > MAX_HISTORY_ENTRIES) {
						fallbackRecentHistory.removeLast();
					}
				}
			}
			auditLogger.recordAsync(new AuditEventCommand(result.syncedAt(), actorUserId, "ACADEMIC_SYNC",
					"ACADEMIC_SNAPSHOT", result.semester(), sourceIp, 200, "SUCCESS",
					"Synced snapshot " + result.snapshotId() + " (classes +" + result.classesCreated() + "/~"
							+ result.classesUpdated() + ", lecturers +" + result.lecturersCreated() + "/~"
							+ result.lecturersUpdated() + ", students +" + result.studentsCreated() + "/~"
							+ result.studentsUpdated() + ")"));
		};

		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					onCommit.run();
				}
			});
		} else {
			onCommit.run();
		}
	}
}
