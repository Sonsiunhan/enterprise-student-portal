package com.ooad.portal.application.courseprojectdelivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.ooad.portal.persistence.repository.projectexecution.MilestoneProgressRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.services.filestorage.internal.storage.InMemoryObjectStorageClient;
import com.ooad.portal.services.notification.NotificationEventType;
import com.ooad.portal.services.notification.internal.broker.InMemoryNotificationEventBroker;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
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
 * End-to-end integration tests for UC17 milestone progress updates, leader-only
 * versioned submissions integrated with MinIO Presigned URLs, idempotency,
 * deadline/quota guards, and Kafka notifications (SON-12).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SubmissionProgressIntegrationTests {

	private static final String VALID_SHA256 = "d".repeat(64);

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
	private RequirementReceptionRepository receptionRepository;

	@Autowired
	private AssignmentRepository assignmentRepository;

	@Autowired
	private AssignmentMilestoneRepository assignmentMilestoneRepository;

	@Autowired
	private StudentGroupRepository studentGroupRepository;

	@Autowired
	private StudentGroupMemberRepository memberRepository;

	@Autowired
	private MilestoneProgressRepository progressRepository;

	@Autowired
	private SubmissionRepository submissionRepository;

	@Autowired
	private FileMetadataRepository fileMetadataRepository;

	@Autowired
	private NotificationRecordRepository notificationRecordRepository;

	@Autowired
	private InMemoryObjectStorageClient inMemoryStorage;

	@Autowired
	private InMemoryNotificationEventBroker notificationBroker;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private TransactionTemplate transactionTemplate;

	private Lecturer lecturer;
	private Student leader;
	private Student member;
	private String memberEmail;
	private CourseClass courseClass;
	private Requirement requirement;
	private RequirementReception reception;
	private Assignment assignment;
	private AssignmentMilestone openMilestone;
	private AssignmentMilestone overdueMilestone;
	private StudentGroup group;
	private Long extraStudentId;
	private java.util.List<Long> createdFileIds;

	@BeforeEach
	void setUp() {
		notificationBroker.clear();
		inMemoryStorage.clear();
		extraStudentId = null;
		createdFileIds = new java.util.ArrayList<>();

		String suffix = UUID.randomUUID().toString().substring(0, 6);
		memberEmail = "member-" + suffix + "@portal.local";

		transactionTemplate.executeWithoutResult(status -> {
			User lecturerUser = userRepository.findByEmailIgnoreCase("lecturer@portal.local").orElseThrow();
			lecturer = lecturerRepository.findById(lecturerUser.getId()).orElseThrow();

			User leaderUser = userRepository.findByEmailIgnoreCase("student@portal.local").orElseThrow();
			leader = studentRepository.findById(leaderUser.getId()).orElseThrow();

			Role studentRole = roleRepository.findByCode("STUDENT").orElseThrow();
			User memberUser = userRepository.save(new User(memberEmail, passwordEncoder.encode("Portal@123"),
					"Thành Viên 2", null, AccountStatus.ACTIVE, studentRole));
			member = studentRepository.save(new Student(memberUser, "SV-M-" + suffix, "CNTT", "K67"));
			extraStudentId = memberUser.getId();

			CourseClass cls = new CourseClass("IT3100-S-" + suffix, "IT3100", "OOAD Sub", "20252", lecturer,
					"EXT-S-" + suffix);
			cls.enrollStudent(leader);
			cls.enrollStudent(member);
			courseClass = courseClassRepository.save(cls);

			User enterpriseUser = userRepository.findByEmailIgnoreCase("enterprise@portal.local").orElseThrow();
			Enterprise enterprise = enterpriseRepository.findById(enterpriseUser.getId()).orElseThrow();

			requirement = requirementRepository.save(new Requirement(enterprise, "Đề tài nộp bài " + suffix, "Mô tả",
					"Mục tiêu", "Java", "Web", RequirementStatus.PUBLISHED, Instant.now().plusSeconds(86400 * 10),
					Instant.now().plusSeconds(86400 * 60)));
			reception = receptionRepository
					.save(new RequirementReception(requirement, lecturer, Instant.now(), "Nhận lớp"));
			assignment = assignmentRepository
					.save(new Assignment(courseClass, reception, "Bài tập nộp " + suffix, null, 1, 5, 2));

			openMilestone = assignmentMilestoneRepository.save(new AssignmentMilestone(assignment, null,
					"Mốc 1: Báo cáo", "PDF báo cáo", 1, Instant.now().plusSeconds(86400 * 7), 2));
			overdueMilestone = assignmentMilestoneRepository.save(new AssignmentMilestone(assignment, null,
					"Mốc 2: Quá hạn", "PDF", 2, Instant.now().minusSeconds(3600), 2));

			group = studentGroupRepository.save(new StudentGroup(assignment, "Nhóm Nộp Bài " + suffix, leader));
			memberRepository.save(new StudentGroupMember(group, leader, Instant.now()));
			memberRepository.save(new StudentGroupMember(group, member, Instant.now()));
		});
	}

	@AfterEach
	void tearDown() {
		submissionRepository.deleteAll();
		progressRepository.deleteAll();
		memberRepository.deleteAll();
		studentGroupRepository.deleteAll();
		assignmentMilestoneRepository.deleteAll();
		if (assignment != null && assignment.getId() != null) {
			assignmentRepository.deleteById(assignment.getId());
		}
		if (reception != null && reception.getId() != null) {
			receptionRepository.deleteById(reception.getId());
		}
		if (requirement != null && requirement.getId() != null) {
			requirementRepository.deleteById(requirement.getId());
		}
		if (courseClass != null && courseClass.getId() != null) {
			courseClassRepository.deleteById(courseClass.getId());
		}
		for (Long fileId : createdFileIds) {
			fileMetadataRepository.deleteById(fileId);
		}
		notificationRecordRepository.deleteAll();
		auditLogRepository.deleteAll();
		if (extraStudentId != null) {
			studentRepository.deleteById(extraStudentId);
			userRepository.deleteById(extraStudentId);
		}
	}

	@Test
	void leaderUpdatesProgressSubmitsVersionedDeliverablesWithIdempotencyAndNotifiesLecturer() throws Exception {
		String leaderToken = loginAndGetAccessToken("student@portal.local", "Portal@123");
		String memberToken = loginAndGetAccessToken(memberEmail, "Portal@123");
		String lecturerToken = loginAndGetAccessToken("lecturer@portal.local", "Portal@123");

		// 1. Update progress to 60%
		String progressBody = objectMapper
				.writeValueAsString(Map.of("progressPercent", 60, "note", "Đã xong 60% thiết kế"));
		mockMvc.perform(patch("/api/v1/milestones/" + openMilestone.getId() + "/progress")
				.header("Authorization", "Bearer " + memberToken).contentType(MediaType.APPLICATION_JSON)
				.content(progressBody)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.progressPercent").value(60))
				.andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

		// 2. Upload PDF via Presigned URL flow as leader
		long fileId1 = uploadConfirmedSubmissionPdf(leaderToken, "bao-cao-v1.pdf");

		// 3. Submit v1 with Idempotency-Key -> 201 Created, versionNumber = 1
		String idemKey1 = "idem-v1-" + UUID.randomUUID();
		String submitBody1 = objectMapper.writeValueAsString(Map.of("fileId", fileId1, "note", "Nộp bản v1"));
		mockMvc.perform(post("/api/v1/milestones/" + openMilestone.getId() + "/submissions")
				.header("Authorization", "Bearer " + leaderToken).header("Idempotency-Key", idemKey1)
				.contentType(MediaType.APPLICATION_JSON).content(submitBody1)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.versionNumber").value(1))
				.andExpect(jsonPath("$.data.fileId").value(fileId1));

		// Verify Kafka notification sent to lecturer and teammate
		assertThat(notificationBroker.getPublishedEvents())
				.anyMatch(ev -> ev.eventType() == NotificationEventType.SUBMISSION_UPLOADED
						&& ev.recipientUserId().equals(lecturer.getUserId()));
		assertThat(notificationBroker.getPublishedEvents())
				.anyMatch(ev -> ev.eventType() == NotificationEventType.SUBMISSION_UPLOADED
						&& ev.recipientUserId().equals(member.getUserId()));

		// 4. Replay same Idempotency-Key -> returns v1 without creating v2
		mockMvc.perform(post("/api/v1/milestones/" + openMilestone.getId() + "/submissions")
				.header("Authorization", "Bearer " + leaderToken).header("Idempotency-Key", idemKey1)
				.contentType(MediaType.APPLICATION_JSON).content(submitBody1)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.versionNumber").value(1));

		// 5. Submit v2 with new key -> versionNumber = 2
		long fileId2 = uploadConfirmedSubmissionPdf(leaderToken, "bao-cao-v2.pdf");
		String submitBody2 = objectMapper.writeValueAsString(
				Map.of("fileId", fileId2, "note", "Nộp bản v2", "idempotencyKey", "idem-v2-" + UUID.randomUUID()));
		mockMvc.perform(post("/api/v1/milestones/" + openMilestone.getId() + "/submissions")
				.header("Authorization", "Bearer " + leaderToken).contentType(MediaType.APPLICATION_JSON)
				.content(submitBody2)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.versionNumber").value(2));

		// 6. Attempt v3 exceeding maxSubmissions (2) -> 409 Conflict
		String submitBody3 = objectMapper.writeValueAsString(Map.of("fileId", fileId2, "note", "Vượt lượt"));
		mockMvc.perform(post("/api/v1/milestones/" + openMilestone.getId() + "/submissions")
				.header("Authorization", "Bearer " + leaderToken).contentType(MediaType.APPLICATION_JSON)
				.content(submitBody3)).andExpect(status().isConflict());

		// 7. Lecturer inspects group milestones workspace -> sees 2 submissions, 0
		// remaining, SUBMITTED
		mockMvc.perform(get("/api/v1/groups/" + group.getId() + "/milestones").header("Authorization",
				"Bearer " + lecturerToken)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].submissionCount").value(2))
				.andExpect(jsonPath("$.data[0].remainingSubmissions").value(0))
				.andExpect(jsonPath("$.data[0].progressStatus").value("SUBMITTED"))
				.andExpect(jsonPath("$.data[0].submissions[0].versionNumber").value(2))
				.andExpect(jsonPath("$.data[0].submissions[1].versionNumber").value(1));
	}

	@Test
	void nonLeaderAndOverdueSubmissionsAreRejected() throws Exception {
		String leaderToken = loginAndGetAccessToken("student@portal.local", "Portal@123");
		String memberToken = loginAndGetAccessToken(memberEmail, "Portal@123");
		long fileId = uploadConfirmedSubmissionPdf(leaderToken, "bao-cao.pdf");

		// Regular member cannot submit -> 403
		String body = objectMapper.writeValueAsString(Map.of("fileId", fileId, "note", "Thành viên nộp"));
		mockMvc.perform(post("/api/v1/milestones/" + openMilestone.getId() + "/submissions")
				.header("Authorization", "Bearer " + memberToken).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isForbidden());

		// Leader submitting to overdue milestone -> 409
		mockMvc.perform(post("/api/v1/milestones/" + overdueMilestone.getId() + "/submissions")
				.header("Authorization", "Bearer " + leaderToken).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict());
	}

	private long uploadConfirmedSubmissionPdf(String bearerToken, String filename) throws Exception {
		String presignBody = objectMapper.writeValueAsString(Map.of("originalFilename", filename, "contentType",
				"application/pdf", "sizeBytes", 2048, "purpose", "SUBMISSION"));
		MvcResult presignRes = mockMvc
				.perform(post("/api/v1/files/presign-upload").header("Authorization", "Bearer " + bearerToken)
						.contentType(MediaType.APPLICATION_JSON).content(presignBody))
				.andExpect(status().isOk()).andReturn();
		String objectKey = objectMapper.readTree(presignRes.getResponse().getContentAsString()).path("data")
				.path("objectKey").asText();

		byte[] validPdf = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
		inMemoryStorage.putObject(objectKey, validPdf, "application/pdf");

		String confirmBody = objectMapper.writeValueAsString(Map.of("objectKey", objectKey, "originalFilename",
				filename, "contentType", "application/pdf", "sha256Hash", VALID_SHA256, "purpose", "SUBMISSION"));
		MvcResult confirmRes = mockMvc
				.perform(post("/api/v1/files/confirm-upload").header("Authorization", "Bearer " + bearerToken)
						.contentType(MediaType.APPLICATION_JSON).content(confirmBody))
				.andExpect(status().isCreated()).andReturn();
		long fileId = objectMapper.readTree(confirmRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();
		createdFileIds.add(fileId);
		return fileId;
	}

	private String loginAndGetAccessToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult res = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("accessToken").asText();
	}
}
