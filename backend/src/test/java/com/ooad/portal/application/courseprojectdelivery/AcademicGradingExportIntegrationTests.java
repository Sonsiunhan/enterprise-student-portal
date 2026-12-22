package com.ooad.portal.application.courseprojectdelivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.evaluation.AcademicEvaluationRepository;
import com.ooad.portal.persistence.repository.evaluation.EnterpriseAcceptanceRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.notification.NotificationEventType;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * End-to-end integration tests for class-isolated milestone deadline extensions
 * and CSV/XLSX assignment grade exports (SON-16, UC14, P1-06).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcademicGradingExportIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private LecturerRepository lecturerRepository;

	@Autowired
	private StudentRepository studentRepository;

	@Autowired
	private EnterpriseRepository enterpriseRepository;

	@Autowired
	private CourseClassRepository courseClassRepository;

	@Autowired
	private RequirementRepository requirementRepository;

	@Autowired
	private MilestoneRepository milestoneRepository;

	@Autowired
	private RequirementReceptionRepository receptionRepository;

	@Autowired
	private AssignmentRepository assignmentRepository;

	@Autowired
	private AssignmentMilestoneRepository assignmentMilestoneRepository;

	@Autowired
	private StudentGroupRepository studentGroupRepository;

	@Autowired
	private StudentGroupMemberRepository studentGroupMemberRepository;

	@Autowired
	private FileMetadataRepository fileMetadataRepository;

	@Autowired
	private SubmissionRepository submissionRepository;

	@Autowired
	private AcademicEvaluationRepository academicEvaluationRepository;

	@Autowired
	private EnterpriseAcceptanceRepository enterpriseAcceptanceRepository;

	@Autowired
	private NotificationRecordRepository notificationRecordRepository;

	@Autowired
	private AuditLogRepository auditLogRepository;

	private Long extraLecturerUserId;
	private String extraLecturerEmail;
	private Long classAId;
	private Long classBId;
	private Long requirementId;
	private Long sourceMilestoneId;
	private Long receptionId;
	private Long assignmentAId;
	private Long assignmentBId;
	private Long groupId;
	private Long submissionA1Id;
	private Long submissionA2Id;
	private Long milestoneA1Id;
	private Long milestoneA2Id;
	private Long milestoneB1Id;
	private Instant milestoneB1OriginalDue;
	private final List<Long> createdFileIds = new ArrayList<>();

	@BeforeEach
	void setUp() {
		String suffix = UUID.randomUUID().toString().substring(0, 6);
		extraLecturerEmail = "other.lect." + suffix + "@portal.local";
		milestoneB1OriginalDue = Instant.now().plus(14, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

		transactionTemplate.executeWithoutResult(status -> {
			Lecturer seededLecturer = lecturerRepository.findByLecturerCode("GV001").orElseThrow();
			Student seededStudent = studentRepository.findByStudentCode("SV001").orElseThrow();
			Enterprise seededEnterprise = enterpriseRepository.findAll().get(0);
			Role lecturerRole = roleRepository.findByCode("LECTURER").orElseThrow();

			User otherUser = userRepository.save(new User(extraLecturerEmail, passwordEncoder.encode("Portal@123"),
					"Other Lecturer", "0900111222", AccountStatus.ACTIVE, lecturerRole));
			Lecturer otherLecturer = lecturerRepository.save(new Lecturer(otherUser, "GVX" + suffix, "CNTT", "ThS."));
			extraLecturerUserId = otherLecturer.getUserId();

			CourseClass classA = new CourseClass("IT3100-A-" + suffix, "IT3100", "OOAD A", "2025-2026-HK1",
					seededLecturer, "EXT-A-" + suffix);
			classA.enrollStudent(seededStudent);
			classA = courseClassRepository.save(classA);
			classAId = classA.getId();

			CourseClass classB = courseClassRepository.save(new CourseClass("IT3100-B-" + suffix, "IT3100", "OOAD B",
					"2025-2026-HK1", seededLecturer, "EXT-B-" + suffix));
			classBId = classB.getId();

			Requirement req = requirementRepository
					.save(new Requirement(seededEnterprise, "Đề tài UC14 " + suffix, "Mô tả", "Mục tiêu", "Java", "Web",
							RequirementStatus.PUBLISHED, Instant.now(), Instant.now().plus(60, ChronoUnit.DAYS)));
			requirementId = req.getId();

			Milestone sourceMilestone = milestoneRepository
					.save(new Milestone(req, "Mốc 1 gốc", "Tài liệu thiết kế", 1, 14));
			sourceMilestoneId = sourceMilestone.getId();

			RequirementReception reception = receptionRepository
					.save(new RequirementReception(req, seededLecturer, Instant.now(), "Tiếp nhận"));
			receptionId = reception.getId();

			Assignment assignmentA = assignmentRepository
					.save(new Assignment(classA, reception, "Đồ án lớp A", "Hướng dẫn A", 1, 5, 3));
			assignmentAId = assignmentA.getId();

			Assignment assignmentB = assignmentRepository
					.save(new Assignment(classB, reception, "Đồ án lớp B", "Hướng dẫn B", 1, 5, 3));
			assignmentBId = assignmentB.getId();

			AssignmentMilestone mA1 = assignmentMilestoneRepository.save(new AssignmentMilestone(assignmentA,
					sourceMilestone, "Mốc 1 lớp A", "Báo cáo 1", 1, Instant.now().plus(7, ChronoUnit.DAYS), 3));
			milestoneA1Id = mA1.getId();

			AssignmentMilestone mA2 = assignmentMilestoneRepository.save(new AssignmentMilestone(assignmentA, null,
					"Mốc 2 lớp A", "Báo cáo 2", 2, Instant.now().plus(21, ChronoUnit.DAYS), 3));
			milestoneA2Id = mA2.getId();

			AssignmentMilestone mB1 = assignmentMilestoneRepository.save(new AssignmentMilestone(assignmentB,
					sourceMilestone, "Mốc 1 lớp B", "Báo cáo 1", 1, milestoneB1OriginalDue, 3));
			milestoneB1Id = mB1.getId();

			StudentGroup group = studentGroupRepository
					.save(new StudentGroup(assignmentA, "Nhóm Xuất Sắc", seededStudent));
			studentGroupMemberRepository.save(new StudentGroupMember(group, seededStudent, Instant.now()));

			FileMetadata f1 = fileMetadataRepository.save(
					new FileMetadata("submission/2026/12/uc14-" + suffix + "-1.pdf", "portal-test-files", "report1.pdf",
							"application/pdf", 256L, "a".repeat(64), FilePurpose.SUBMISSION, seededStudent.getUser()));
			createdFileIds.add(f1.getId());
			FileMetadata f2 = fileMetadataRepository.save(
					new FileMetadata("submission/2026/12/uc14-" + suffix + "-2.pdf", "portal-test-files", "report2.pdf",
							"application/pdf", 512L, "b".repeat(64), FilePurpose.SUBMISSION, seededStudent.getUser()));
			createdFileIds.add(f2.getId());

			Submission sub1 = submissionRepository.save(new Submission(group, mA1, 1, f1, seededStudent, "Nộp mốc 1",
					"uc14-idem-1-" + suffix, Instant.now()));
			Submission sub2 = submissionRepository.save(new Submission(group, mA2, 1, f2, seededStudent, "Nộp mốc 2",
					"uc14-idem-2-" + suffix, Instant.now()));

			groupId = group.getId();
			submissionA1Id = sub1.getId();
			submissionA2Id = sub2.getId();
			AcademicEvaluation eval1 = new AcademicEvaluation(sub1, seededLecturer, new BigDecimal("8.50"), "Khá tốt");
			eval1.publish(Instant.now());
			academicEvaluationRepository.save(eval1);
			academicEvaluationRepository
					.save(new AcademicEvaluation(sub2, seededLecturer, new BigDecimal("9.50"), "Rất tốt"));

			enterpriseAcceptanceRepository.save(new EnterpriseAcceptance(sub1, seededEnterprise,
					AcceptanceStatus.APPROVED, "Đạt yêu cầu doanh nghiệp", Instant.now()));
		});
	}

	@AfterEach
	void tearDown() {
		auditLogRepository.deleteAll();
		notificationRecordRepository.deleteAll();
		academicEvaluationRepository.deleteAll();
		enterpriseAcceptanceRepository.deleteAll();
		submissionRepository.deleteAll();
		studentGroupMemberRepository.deleteAll();
		studentGroupRepository.deleteAll();
		assignmentMilestoneRepository.deleteAll();
		if (assignmentAId != null) {
			assignmentRepository.deleteById(assignmentAId);
		}
		if (assignmentBId != null) {
			assignmentRepository.deleteById(assignmentBId);
		}
		if (receptionId != null) {
			receptionRepository.deleteById(receptionId);
		}
		if (sourceMilestoneId != null) {
			milestoneRepository.deleteById(sourceMilestoneId);
		}
		if (requirementId != null) {
			requirementRepository.deleteById(requirementId);
		}
		if (classAId != null) {
			courseClassRepository.deleteById(classAId);
		}
		if (classBId != null) {
			courseClassRepository.deleteById(classBId);
		}
		if (!createdFileIds.isEmpty()) {
			fileMetadataRepository.deleteAllById(createdFileIds);
			createdFileIds.clear();
		}
		if (extraLecturerUserId != null) {
			lecturerRepository.deleteById(extraLecturerUserId);
			userRepository.deleteById(extraLecturerUserId);
		}
	}

	@Test
	void lecturerExtendsClassMilestoneWithoutAffectingTemplateOrOtherClass() throws Exception {
		String lecturerToken = loginAndGetToken("lecturer@portal.local", "Portal@123");
		Instant newDueAt = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

		mockMvc.perform(patch("/api/v1/lecturer/milestones/{id}/deadline", milestoneA1Id)
				.header("Authorization", "Bearer " + lecturerToken).contentType(MediaType.APPLICATION_JSON).content("""
						{
						  "newDueAt": "%s",
						  "reason": "Gia hạn thêm cho lớp A kiểm thử tích hợp"
						}
						""".formatted(newDueAt.toString()))).andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data.id").value(milestoneA1Id))
				.andExpect(jsonPath("$.data.dueAt").value(newDueAt.toString()));

		// Verify isolation (P1-06): Class B milestone and Enterprise template are
		// untouched
		AssignmentMilestone reloadedB = assignmentMilestoneRepository.findById(milestoneB1Id).orElseThrow();
		assertThat(reloadedB.getDueAt()).isEqualTo(milestoneB1OriginalDue);
		Milestone reloadedTemplate = milestoneRepository.findById(sourceMilestoneId).orElseThrow();
		assertThat(reloadedTemplate.getDueOffsetDays()).isEqualTo(14);

		// Earlier deadline is rejected
		mockMvc.perform(patch("/api/v1/lecturer/milestones/{id}/deadline", milestoneA1Id)
				.header("Authorization", "Bearer " + lecturerToken).contentType(MediaType.APPLICATION_JSON).content("""
						{
						  "newDueAt": "%s",
						  "reason": "Thử rút ngắn"
						}
						""".formatted(Instant.now().plus(1, ChronoUnit.DAYS).toString())))
				.andExpect(status().isBadRequest());
	}

	@Test
	void lecturerExportsConsolidatedGradesInCsvAndXlsx() throws Exception {
		String lecturerToken = loginAndGetToken("lecturer@portal.local", "Portal@123");

		// CSV export
		MvcResult csvRes = mockMvc
				.perform(get("/api/v1/lecturer/assignments/{id}/grades/export", assignmentAId)
						.header("Authorization", "Bearer " + lecturerToken).param("format", "CSV"))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Type", Matchers.containsString("text/csv")))
				.andExpect(header().string("Content-Disposition", Matchers.containsString(".csv")))
				.andExpect(header().string("X-Export-Record-Count", "1")).andReturn();

		String csv = new String(csvRes.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
		assertThat(csv).startsWith("\uFEFFGroup ID,Group Name,");
		assertThat(csv).contains("Nhóm Xuất Sắc");
		assertThat(csv).contains("8.50,Published,APPROVED,9.50,Draft,N/A,9.00");

		// XLSX export
		MvcResult xlsxRes = mockMvc
				.perform(get("/api/v1/lecturer/assignments/{id}/grades/export", assignmentAId)
						.header("Authorization", "Bearer " + lecturerToken).param("format", "XLSX"))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Type",
						"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
				.andExpect(header().string("Content-Disposition", Matchers.containsString(".xlsx")))
				.andExpect(header().string("X-Export-Record-Count", "1")).andReturn();

		try (XSSFWorkbook wb = new XSSFWorkbook(
				new ByteArrayInputStream(xlsxRes.getResponse().getContentAsByteArray()))) {
			Sheet sheet = wb.getSheet("Grade Summary");
			assertThat(sheet).isNotNull();
			assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("Nhóm Xuất Sắc");
			int lastCol = sheet.getRow(0).getLastCellNum() - 1;
			assertThat(sheet.getRow(1).getCell(lastCol).getStringCellValue()).isEqualTo("9.00");
		}
	}

	@Test
	void otherLecturerAndStudentAreForbiddenFromDeadlineExtensionAndGradeExport() throws Exception {
		String otherLecturerToken = loginAndGetToken(extraLecturerEmail, "Portal@123");
		String studentToken = loginAndGetToken("student@portal.local", "Portal@123");
		String body = """
				{"newDueAt": "%s", "reason": "Unauthorized"}
				""".formatted(Instant.now().plus(40, ChronoUnit.DAYS).toString());

		mockMvc.perform(patch("/api/v1/lecturer/milestones/{id}/deadline", milestoneA1Id)
				.header("Authorization", "Bearer " + otherLecturerToken).contentType(MediaType.APPLICATION_JSON)
				.content(body)).andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/lecturer/assignments/{id}/grades/export", assignmentAId).header("Authorization",
				"Bearer " + otherLecturerToken)).andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/v1/lecturer/milestones/{id}/deadline", milestoneA1Id)
				.header("Authorization", "Bearer " + studentToken).contentType(MediaType.APPLICATION_JSON)
				.content(body)).andExpect(status().isForbidden());

		mockMvc.perform(get("/api/v1/lecturer/assignments/{id}/grades/export", assignmentAId).header("Authorization",
				"Bearer " + studentToken)).andExpect(status().isForbidden());
	}

	private String loginAndGetToken(String email, String password) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email":"%s","password":"%s"}
				""".formatted(email, password))).andExpect(status().isOk()).andReturn();
		JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
		return root.path("data").path("accessToken").asText();
	}

	private Long submitRevision() {
		return transactionTemplate.execute(status -> {
			var first = submissionRepository.findById(submissionA1Id).orElseThrow();
			return submissionRepository.save(new Submission(first.getGroup(), first.getAssignmentMilestone(), 2,
					first.getFile(), first.getSubmittedBy(), "Revision", UUID.randomUUID().toString(), Instant.now()))
					.getId();
		});
	}

	@Test
	void enterpriseReviewsOnlyLatestVersionAndUpdatesDecision() throws Exception {
		Long revision = submitRevision();
		String auth = "Bearer " + loginAndGetToken("enterprise@portal.local", "Portal@123");
		String list = "/api/v1/enterprise/milestones/" + sourceMilestoneId + "/submissions";
		mockMvc.perform(get(list).header("Authorization", auth)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].submission.id").value(revision));
		String path = "/api/v1/enterprise/submissions/" + revision + "/acceptance";
		mockMvc.perform(post(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
		for (String decision : List.of("NEEDS_REVISION", "APPROVED")) {
			mockMvc.perform(post(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content("""
					{"status":"%s","feedback":"Review"}
					""".formatted(decision))).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.status").value(decision));
		}
		mockMvc.perform(get(list).header("Authorization", auth))
				.andExpect(jsonPath("$.data[0].acceptance.status").value("APPROVED"));
		assertThat(notificationRecordRepository.findAll())
				.filteredOn(n -> n.getEventType() == NotificationEventType.ACCEPTANCE_RECORDED).hasSize(2);
		mockMvc.perform(
				get(list).header("Authorization", "Bearer " + loginAndGetToken("student@portal.local", "Portal@123")))
				.andExpect(status().isForbidden());
	}

	@Test
	void lecturerGradesRevisionAndPublishesOnlyOnce() throws Exception {
		Long revision = submitRevision();
		String auth = "Bearer " + loginAndGetToken("lecturer@portal.local", "Portal@123");
		String other = "Bearer " + loginAndGetToken(extraLecturerEmail, "Portal@123");
		String list = "/api/v1/lecturer/milestones/" + milestoneA1Id + "/submissions";
		mockMvc.perform(get(list).header("Authorization", other)).andExpect(status().isForbidden());
		mockMvc.perform(get(list).header("Authorization", auth)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].submissions.length()").value(2))
				.andExpect(jsonPath("$.data[0].submissions[0].submission.id").value(revision));
		String path = "/api/v1/lecturer/submissions/" + revision + "/grade";
		for (String score : List.of("null", "-0.01", "10.01", "9.999")) {
			mockMvc.perform(post(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
					.content("{\"score\":" + score + "}")).andExpect(status().isBadRequest());
		}
		String body = """
				{"score":10,"comment":"Excellent"}
				""";
		mockMvc.perform(post(path).header("Authorization", other).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isForbidden());
		mockMvc.perform(post(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
				.content("{\"score\":0}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.published").value(false));
		Long id = academicEvaluationRepository.findBySubmissionId(revision).orElseThrow().getId();
		mockMvc.perform(post(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
		String publish = "/api/v1/lecturer/evaluations/" + id + "/publish";
		mockMvc.perform(patch(publish).header("Authorization", other)).andExpect(status().isForbidden());
		for (int i = 0; i < 2; i++) {
			mockMvc.perform(patch(publish).header("Authorization", auth)).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.published").value(true))
					.andExpect(jsonPath("$.data.score").value(10.0));
		}
		mockMvc.perform(post(path).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict());
		assertThat(notificationRecordRepository.findAll())
				.filteredOn(n -> n.getEventType() == NotificationEventType.GRADE_PUBLISHED).hasSize(1);
	}

	@Test
	void onlyGroupMembersSeePublishedResultsAndEnterpriseFeedbackByMilestone() throws Exception {
		String auth = "Bearer " + loginAndGetToken("student@portal.local", "Portal@123");
		String path = "/api/v1/student/groups/" + groupId + "/evaluations";
		mockMvc.perform(get(path).header("Authorization", auth)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(2))
				.andExpect(jsonPath("$.data[0].milestone.id").value(milestoneA1Id))
				.andExpect(jsonPath("$.data[0].academicResults[0].score").value(8.5))
				.andExpect(jsonPath("$.data[0].acceptanceResults[0].status").value("APPROVED"))
				.andExpect(jsonPath("$.data[0].acceptanceResults[0].feedback").value("Đạt yêu cầu doanh nghiệp"))
				.andExpect(jsonPath("$.data[1].milestone.id").value(milestoneA2Id))
				.andExpect(jsonPath("$.data[1].academicResults").isEmpty())
				.andExpect(jsonPath("$.data[1].acceptanceResults").isEmpty());
		Long gradeId = academicEvaluationRepository.findBySubmissionId(submissionA2Id).orElseThrow().getId();
		mockMvc.perform(patch("/api/v1/lecturer/evaluations/{id}/publish", gradeId).header("Authorization",
				"Bearer " + loginAndGetToken("lecturer@portal.local", "Portal@123"))).andExpect(status().isOk());
		mockMvc.perform(get(path).header("Authorization", auth)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data[1].academicResults[0].score").value(9.5));
		transactionTemplate.executeWithoutResult(status -> studentGroupMemberRepository.deleteByGroupId(groupId));
		mockMvc.perform(get(path).header("Authorization", auth)).andExpect(status().isForbidden());
	}
}
