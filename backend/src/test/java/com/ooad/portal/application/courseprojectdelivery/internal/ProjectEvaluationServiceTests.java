package com.ooad.portal.application.courseprojectdelivery.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import com.ooad.portal.application.auditandmonitoring.dto.response.ExportResult;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ExtendMilestoneDeadlineRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentMilestoneResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.evaluation.AcademicEvaluation;
import com.ooad.portal.domain.evaluation.AcceptanceStatus;
import com.ooad.portal.domain.evaluation.EnterpriseAcceptance;
import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.evaluation.AcademicEvaluationRepository;
import com.ooad.portal.persistence.repository.evaluation.EnterpriseAcceptanceRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationCommand;
import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ProjectEvaluationService} covering class-specific
 * milestone deadline extension and CSV/XLSX grade exports (SON-16, UC14).
 *
 * @author @Sonsiunhan
 */
class ProjectEvaluationServiceTests {

	private AssignmentRepository assignmentRepository;
	private AssignmentMilestoneRepository assignmentMilestoneRepository;
	private CourseClassRepository courseClassRepository;
	private StudentGroupRepository studentGroupRepository;
	private StudentGroupMemberRepository studentGroupMemberRepository;
	private SubmissionRepository submissionRepository;
	private AcademicEvaluationRepository academicEvaluationRepository;
	private EnterpriseAcceptanceRepository enterpriseAcceptanceRepository;
	private INotificationService notificationService;
	private ProjectEvaluationService service;

	private Lecturer lecturer;
	private Student student;
	private Enterprise enterprise;
	private CourseClass courseClass;
	private Assignment assignment;
	private Milestone templateMilestone;
	private AssignmentMilestone milestone1;
	private AssignmentMilestone milestone2;

	@BeforeEach
	void setUp() throws Exception {
		assignmentRepository = mock(AssignmentRepository.class);
		assignmentMilestoneRepository = mock(AssignmentMilestoneRepository.class);
		courseClassRepository = mock(CourseClassRepository.class);
		studentGroupRepository = mock(StudentGroupRepository.class);
		studentGroupMemberRepository = mock(StudentGroupMemberRepository.class);
		submissionRepository = mock(SubmissionRepository.class);
		academicEvaluationRepository = mock(AcademicEvaluationRepository.class);
		enterpriseAcceptanceRepository = mock(EnterpriseAcceptanceRepository.class);
		notificationService = mock(INotificationService.class);

		service = new ProjectEvaluationService(assignmentRepository, assignmentMilestoneRepository,
				courseClassRepository, studentGroupRepository, studentGroupMemberRepository, submissionRepository,
				academicEvaluationRepository, enterpriseAcceptanceRepository, notificationService);

		Role lectRole = new Role("LECTURER", "GV", "GV");
		Role stuRole = new Role("STUDENT", "SV", "SV");
		Role entRole = new Role("ENTERPRISE", "DN", "DN");

		User lectUser = new User("gv@portal.local", "hash", "TS. GV", "0901", AccountStatus.ACTIVE, lectRole);
		setField(lectUser, "id", 10L);
		lecturer = new Lecturer(lectUser, "GV001", "CNTT", "TS.");
		setField(lecturer, "userId", 10L);

		User stuUser = new User("sv@portal.local", "hash", "Nguyen SV", "0902", AccountStatus.ACTIVE, stuRole);
		setField(stuUser, "id", 20L);
		student = new Student(stuUser, "SV001", "SE", "K69");
		setField(student, "userId", 20L);

		User entUser = new User("dn@portal.local", "hash", "DN", "0903", AccountStatus.ACTIVE, entRole);
		setField(entUser, "id", 30L);
		enterprise = new Enterprise(entUser, "Acme Corp", "0101", "Rep", null, null, null);
		setField(enterprise, "userId", 30L);

		courseClass = new CourseClass("IT3100-01", "IT3100", "OOAD", "2025-2026-HK1", lecturer, "EXT-1");
		setField(courseClass, "id", 100L);
		courseClass.enrollStudent(student);

		Requirement req = new Requirement(enterprise, "Req", "Desc", "Obj", "Java", "Web", RequirementStatus.PUBLISHED,
				Instant.now(), Instant.now().plusSeconds(86400 * 60));
		templateMilestone = new Milestone(req, "Mốc gốc", "Báo cáo", 1, 14);
		setField(templateMilestone, "id", 500L);
		RequirementReception reception = new RequirementReception(req, lecturer, Instant.now(), "OK");

		assignment = new Assignment(courseClass, reception, "Đồ án OOAD", "Làm nhóm", 1, 5, 3);
		setField(assignment, "id", 200L);

		milestone1 = new AssignmentMilestone(assignment, templateMilestone, "Mốc 1", "Báo cáo 1", 1,
				Instant.now().plusSeconds(86400 * 7), 3);
		setField(milestone1, "id", 301L);
		milestone2 = new AssignmentMilestone(assignment, null, "Mốc 2", "Báo cáo 2", 2,
				Instant.now().plusSeconds(86400 * 14), 3);
		setField(milestone2, "id", 302L);
	}

	@Test
	void extendDeadlineRejectsNonOwnerLecturer() {
		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(301L)).thenReturn(Optional.of(milestone1));

		assertThatThrownBy(() -> service.extendDeadline(999L, 301L,
				new ExtendMilestoneDeadlineRequest(Instant.now().plusSeconds(86400 * 20), "Lý do")))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.FORBIDDEN);
	}

	@Test
	void extendDeadlineRejectsEarlierDueDate() {
		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(301L)).thenReturn(Optional.of(milestone1));

		assertThatThrownBy(() -> service.extendDeadline(10L, 301L,
				new ExtendMilestoneDeadlineRequest(Instant.now().plusSeconds(3600), "Rút ngắn")))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void extendDeadlineUpdatesClassMilestoneOnlyAndNotifiesStudents() {
		Instant newDueAt = Instant.now().plusSeconds(86400 * 30);
		when(assignmentMilestoneRepository.findWithAssignmentDetailsById(301L)).thenReturn(Optional.of(milestone1));
		when(assignmentMilestoneRepository.save(any(AssignmentMilestone.class))).thenAnswer(inv -> inv.getArgument(0));
		when(courseClassRepository.findWithStudentsById(100L)).thenReturn(Optional.of(courseClass));

		AssignmentMilestoneResponse res = service.extendDeadline(10L, 301L,
				new ExtendMilestoneDeadlineRequest(newDueAt, "Bổ sung thời gian kiểm thử"));

		assertThat(res.dueAt()).isEqualTo(newDueAt);
		assertThat(templateMilestone.getDueOffsetDays()).isEqualTo(14);
		verify(notificationService).send(any(NotificationCommand.class));
	}

	@Test
	void exportGradesGeneratesCsvAndXlsxWithAverageScore() throws Exception {
		StudentGroup group = new StudentGroup(assignment, "=Team Alpha", student);
		setField(group, "id", 401L);
		StudentGroupMember member = new StudentGroupMember(group, student, Instant.now());

		FileMetadata file = new FileMetadata("bucket", "sub/a.pdf", "a.pdf", "application/pdf", 100L, "a".repeat(64),
				FilePurpose.SUBMISSION, student.getUser());
		Submission sub1 = new Submission(group, milestone1, 1, file, student, "note1", "idem-1", Instant.now());
		setField(sub1, "id", 601L);
		Submission sub2 = new Submission(group, milestone2, 1, file, student, "note2", "idem-2", Instant.now());
		setField(sub2, "id", 602L);

		AcademicEvaluation eval1 = new AcademicEvaluation(sub1, lecturer, new BigDecimal("8.50"), "Tốt");
		eval1.publish(Instant.now());
		AcademicEvaluation eval2 = new AcademicEvaluation(sub2, lecturer, new BigDecimal("9.50"), "Xuất sắc");
		EnterpriseAcceptance acc1 = new EnterpriseAcceptance(sub1, enterprise, AcceptanceStatus.APPROVED, "Đạt",
				Instant.now());

		when(assignmentRepository.findById(200L)).thenReturn(Optional.of(assignment));
		when(assignmentMilestoneRepository.findByAssignmentIdOrderByOrderIndexAsc(200L))
				.thenReturn(List.of(milestone1, milestone2));
		when(studentGroupRepository.findByAssignmentIdOrderByNameAsc(200L)).thenReturn(List.of(group));
		when(studentGroupMemberRepository.findWithStudentByGroupIdOrderByJoinedAtAsc(401L)).thenReturn(List.of(member));
		when(submissionRepository.findByAssignmentMilestoneAssignmentIdOrderByVersionNumberDesc(200L))
				.thenReturn(List.of(sub1, sub2));
		when(academicEvaluationRepository.findBySubmissionAssignmentMilestoneAssignmentId(200L))
				.thenReturn(List.of(eval1, eval2));
		when(enterpriseAcceptanceRepository.findBySubmissionAssignmentMilestoneAssignmentId(200L))
				.thenReturn(List.of(acc1));

		ExportResult csvRes = service.exportGrades(10L, 200L, ExportFormat.CSV);
		String csvText = new String(csvRes.content(), StandardCharsets.UTF_8);
		assertThat(csvRes.recordCount()).isEqualTo(1);
		assertThat(csvText).startsWith("\uFEFFGroup ID,Group Name,");
		assertThat(csvText).contains("'=Team Alpha");
		assertThat(csvText).contains("8.50,Published,APPROVED,9.50,Draft,N/A,9.00");

		ExportResult xlsxRes = service.exportGrades(10L, 200L, ExportFormat.XLSX);
		try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxRes.content()))) {
			Sheet sheet = wb.getSheet("Grade Summary");
			assertThat(sheet).isNotNull();
			int lastCol = sheet.getRow(0).getLastCellNum() - 1;
			assertThat(sheet.getRow(0).getCell(lastCol).getStringCellValue()).isEqualTo("Average Score");
			assertThat(sheet.getRow(1).getCell(lastCol).getStringCellValue()).isEqualTo("9.00");
		}
	}

	private void setField(Object target, String fieldName, Object value) throws Exception {
		Field field = target.getClass().getDeclaredField(fieldName);
		field.setAccessible(true);
		field.set(target, value);
	}
}
