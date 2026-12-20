package com.ooad.portal.application.courseprojectdelivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.classandgroup.StudentGroup;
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
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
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
import com.ooad.portal.services.notification.internal.broker.InMemoryNotificationEventBroker;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
 * End-to-end integration tests for UC13 lecturer class listing, task
 * assignment, milestone cloning independence, submission-guarded cancellation,
 * RBAC enforcement, and Kafka student notifications (SON-10).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskAssignmentIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private AuditLogRepository auditLogRepository;

	@Autowired
	private RoleRepository roleRepository;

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
	private FileMetadataRepository fileMetadataRepository;

	@Autowired
	private SubmissionRepository submissionRepository;

	@Autowired
	private NotificationRecordRepository notificationRecordRepository;

	@Autowired
	private InMemoryNotificationEventBroker notificationBroker;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private TransactionTemplate transactionTemplate;

	private Lecturer seededLecturer;
	private Student seededStudent;
	private CourseClass ownedClass;
	private Requirement publishedRequirement;
	private Milestone sourceMilestone1;
	private Milestone sourceMilestone2;
	private RequirementReception lecturerReception;
	private Long extraLecturerUserId;

	@BeforeEach
	void setUp() {
		notificationBroker.clear();
		extraLecturerUserId = null;

		User lecturerUser = userRepository.findByEmailIgnoreCase("lecturer@portal.local").orElseThrow();
		seededLecturer = lecturerRepository.findById(lecturerUser.getId()).orElseThrow();

		User studentUser = userRepository.findByEmailIgnoreCase("student@portal.local").orElseThrow();
		seededStudent = studentRepository.findById(studentUser.getId()).orElseThrow();

		User enterpriseUser = userRepository.findByEmailIgnoreCase("enterprise@portal.local").orElseThrow();
		Enterprise enterprise = enterpriseRepository.findById(enterpriseUser.getId()).orElseThrow();

		String suffix = UUID.randomUUID().toString().substring(0, 6);
		CourseClass cls = new CourseClass("IT3100-" + suffix, "IT3100", "OOAD Project", "20252", seededLecturer,
				"EXT-" + suffix);
		cls.enrollStudent(seededStudent);
		ownedClass = courseClassRepository.save(cls);

		Requirement req = new Requirement(enterprise, "Yêu cầu thực tế " + suffix, "Mô tả bài toán", "Mục tiêu",
				"Spring Boot", "Software", RequirementStatus.PUBLISHED, Instant.now().plusSeconds(86400 * 10),
				Instant.now().plusSeconds(86400 * 60));
		publishedRequirement = requirementRepository.save(req);

		sourceMilestone1 = milestoneRepository
				.save(new Milestone(publishedRequirement, "Mốc 1 gốc", "Tài liệu đặc tả", 1, 14));
		sourceMilestone2 = milestoneRepository
				.save(new Milestone(publishedRequirement, "Mốc 2 gốc", "Bản chạy thử", 2, 35));

		lecturerReception = receptionRepository
				.save(new RequirementReception(publishedRequirement, seededLecturer, Instant.now(), "Tiếp nhận lớp"));
	}

	@AfterEach
	void tearDown() {
		submissionRepository.deleteAll();
		studentGroupRepository.deleteAll();
		assignmentMilestoneRepository.deleteAll();
		assignmentRepository.deleteAll();
		if (lecturerReception != null && lecturerReception.getId() != null) {
			receptionRepository.deleteById(lecturerReception.getId());
		}
		if (sourceMilestone1 != null && sourceMilestone1.getId() != null) {
			milestoneRepository.deleteById(sourceMilestone1.getId());
		}
		if (sourceMilestone2 != null && sourceMilestone2.getId() != null) {
			milestoneRepository.deleteById(sourceMilestone2.getId());
		}
		if (publishedRequirement != null && publishedRequirement.getId() != null) {
			requirementRepository.deleteById(publishedRequirement.getId());
		}
		if (ownedClass != null && ownedClass.getId() != null) {
			courseClassRepository.deleteById(ownedClass.getId());
		}
		auditLogRepository.deleteAll();
		if (extraLecturerUserId != null) {
			lecturerRepository.deleteById(extraLecturerUserId);
			userRepository.deleteById(extraLecturerUserId);
		}
	}

	@Test
	void lecturerListsClassesAssignsTaskUpdatesAndCancelsWithNotifications() throws Exception {
		String lecturerToken = loginAndGetAccessToken("lecturer@portal.local", "Portal@123");

		// 1. List lecturer classes
		mockMvc.perform(get("/api/v1/lecturer/classes").header("Authorization", "Bearer " + lecturerToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[?(@.id == " + ownedClass.getId() + ")].studentCount").value(1));

		// 2. Assign task (auto-clone milestones from source requirement)
		String assignBody = objectMapper.writeValueAsString(Map.of("courseClassId", ownedClass.getId(), "receptionId",
				lecturerReception.getId(), "title", "Đồ án lớp IT3100", "instructions", "Tạo nhóm 3-5 sinh viên",
				"minGroupSize", 3, "maxGroupSize", 5, "maxSubmissionsPerMilestone", 3));

		MvcResult assignRes = mockMvc
				.perform(post("/api/v1/lecturer/assignments").header("Authorization", "Bearer " + lecturerToken)
						.contentType(MediaType.APPLICATION_JSON).content(assignBody))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("ACTIVE"))
				.andExpect(jsonPath("$.data.milestones.length()").value(2))
				.andExpect(jsonPath("$.data.milestones[0].sourceMilestoneId").value(sourceMilestone1.getId()))
				.andExpect(jsonPath("$.data.milestones[0].title").value("Mốc 1 gốc")).andReturn();

		long assignmentId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();

		// Verify Kafka notification emitted for enrolled student
		assertThat(notificationBroker.getPublishedEvents())
				.anyMatch(ev -> ev.eventType() == NotificationEventType.TASK_ASSIGNED
						&& ev.recipientUserId().equals(seededStudent.getUserId())
						&& Long.valueOf(assignmentId).equals(ev.referenceId()));
		assertThat(notificationRecordRepository.countByRecipientUserIdAndReadFalse(seededStudent.getUserId()))
				.isGreaterThanOrEqualTo(1);

		// 3. Update assignment and customize class milestones (source milestones stay
		// untouched)
		Instant customDue1 = Instant.now().plusSeconds(86400 * 20);
		Instant customDue2 = Instant.now().plusSeconds(86400 * 45);
		String updateBody = objectMapper
				.writeValueAsString(Map.of("title", "Đồ án lớp IT3100 (Đã chỉnh)", "instructions", "Cập nhật hạn nộp",
						"minGroupSize", 2, "maxGroupSize", 4, "maxSubmissionsPerMilestone", 4, "milestones",
						List.of(Map.of("sourceMilestoneId", sourceMilestone1.getId(), "title", "Mốc 1 riêng của lớp",
								"deliverableDescription", "PDF báo cáo", "orderIndex", 1, "dueAt",
								customDue1.toString(), "maxSubmissions", 4),
								Map.of("sourceMilestoneId", sourceMilestone2.getId(), "title", "Mốc 2 riêng của lớp",
										"deliverableDescription", "Source + Video", "orderIndex", 2, "dueAt",
										customDue2.toString(), "maxSubmissions", 5))));

		mockMvc.perform(
				put("/api/v1/lecturer/assignments/" + assignmentId).header("Authorization", "Bearer " + lecturerToken)
						.contentType(MediaType.APPLICATION_JSON).content(updateBody))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("Đồ án lớp IT3100 (Đã chỉnh)"))
				.andExpect(jsonPath("$.data.milestones[0].title").value("Mốc 1 riêng của lớp"));

		// Verify source enterprise milestone is untouched
		Milestone reloadedSource = milestoneRepository.findById(sourceMilestone1.getId()).orElseThrow();
		assertThat(reloadedSource.getTitle()).isEqualTo("Mốc 1 gốc");

		// 4. Cancel assignment (no submissions yet) -> 200 CANCELLED
		mockMvc.perform(delete("/api/v1/lecturer/assignments/" + assignmentId).header("Authorization",
				"Bearer " + lecturerToken)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("CANCELLED"));
	}

	@Test
	void cancelAssignmentBlockedWhenStudentGroupHasSubmitted() throws Exception {
		String lecturerToken = loginAndGetAccessToken("lecturer@portal.local", "Portal@123");

		String assignBody = objectMapper.writeValueAsString(Map.of("courseClassId", ownedClass.getId(), "receptionId",
				lecturerReception.getId(), "title", "Bài tập có nhóm nộp bài", "minGroupSize", 1, "maxGroupSize", 5,
				"maxSubmissionsPerMilestone", 3));

		MvcResult assignRes = mockMvc
				.perform(post("/api/v1/lecturer/assignments").header("Authorization", "Bearer " + lecturerToken)
						.contentType(MediaType.APPLICATION_JSON).content(assignBody))
				.andExpect(status().isCreated()).andReturn();

		long assignmentId = objectMapper.readTree(assignRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();

		// Seed a student group and a submission on milestone 1
		Assignment assignment = assignmentRepository.findById(assignmentId).orElseThrow();
		AssignmentMilestone firstMilestone = assignmentMilestoneRepository
				.findByAssignmentIdOrderByOrderIndexAsc(assignmentId).get(0);
		StudentGroup group = studentGroupRepository.save(new StudentGroup(assignment, "Nhóm 1", seededStudent));
		FileMetadata file = fileMetadataRepository.save(new FileMetadata(
				"submission/2026/12/" + UUID.randomUUID() + "-report.pdf", "portal-files", "report.pdf",
				"application/pdf", 1024L, "a".repeat(64), FilePurpose.SUBMISSION, seededStudent.getUser()));
		submissionRepository.save(new Submission(group, firstMilestone, 1, file, seededStudent, "Nộp bản 1",
				"idem-" + UUID.randomUUID(), Instant.now()));

		// Attempting to cancel must fail with 409 CONFLICT
		mockMvc.perform(delete("/api/v1/lecturer/assignments/" + assignmentId).header("Authorization",
				"Bearer " + lecturerToken)).andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONFLICT"));
	}

	@Test
	void studentForbiddenAndOtherLecturerCannotAssignOwnedClass() throws Exception {
		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");
		mockMvc.perform(get("/api/v1/lecturer/classes").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());

		// Create a second lecturer inside a single transaction (@MapsId requires
		// managed User)
		String otherEmail = "other-lecturer-" + UUID.randomUUID().toString().substring(0, 6) + "@portal.local";
		transactionTemplate.executeWithoutResult(status -> {
			Role lecturerRole = roleRepository.findByCode("LECTURER").orElseThrow();
			User otherUser = userRepository.save(new User(otherEmail, passwordEncoder.encode("Portal@123"), "GV Khác",
					null, com.ooad.portal.domain.accountmanagement.AccountStatus.ACTIVE, lecturerRole));
			lecturerRepository
					.save(new Lecturer(otherUser, "GV-" + UUID.randomUUID().toString().substring(0, 6), "CNTT", "ThS"));
			extraLecturerUserId = otherUser.getId();
		});

		String otherToken = loginAndGetAccessToken(otherEmail, "Portal@123");
		String assignBody = objectMapper.writeValueAsString(Map.of("courseClassId", ownedClass.getId(), "receptionId",
				lecturerReception.getId(), "title", "Cố giao vào lớp người khác", "minGroupSize", 2, "maxGroupSize", 4,
				"maxSubmissionsPerMilestone", 3));

		mockMvc.perform(post("/api/v1/lecturer/assignments").header("Authorization", "Bearer " + otherToken)
				.contentType(MediaType.APPLICATION_JSON).content(assignBody)).andExpect(status().isForbidden());
	}

	private String loginAndGetAccessToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult res = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("accessToken").asText();
	}
}
