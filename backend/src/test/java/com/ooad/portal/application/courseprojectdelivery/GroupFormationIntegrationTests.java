package com.ooad.portal.application.courseprojectdelivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.classandgroup.GroupInvitationRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.services.notification.NotificationEventType;
import com.ooad.portal.services.notification.internal.broker.InMemoryNotificationEventBroker;
import java.time.Instant;
import java.util.ArrayList;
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
 * End-to-end integration tests for UC16 student group formation, invitation
 * workflow, P1-07 leadership transfer, leave/disband rules, and Kafka
 * notifications (SON-11).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GroupFormationIntegrationTests {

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
	private StudentGroupRepository studentGroupRepository;

	@Autowired
	private StudentGroupMemberRepository memberRepository;

	@Autowired
	private GroupInvitationRepository invitationRepository;

	@Autowired
	private com.ooad.portal.persistence.repository.services.NotificationRecordRepository notificationRecordRepository;

	@Autowired
	private InMemoryNotificationEventBroker notificationBroker;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private TransactionTemplate transactionTemplate;

	private Student student1;
	private Student student2;
	private Student outsiderStudent;
	private String student2Email;
	private String outsiderEmail;
	private CourseClass courseClass;
	private Requirement requirement;
	private RequirementReception reception;
	private Assignment assignment;
	private List<Long> extraStudentIds;

	@BeforeEach
	void setUp() {
		notificationBroker.clear();
		extraStudentIds = new ArrayList<>();

		String suffix = UUID.randomUUID().toString().substring(0, 6);
		student2Email = "sv2-" + suffix + "@portal.local";
		outsiderEmail = "sv3-" + suffix + "@portal.local";

		transactionTemplate.executeWithoutResult(status -> {
			User lecturerUser = userRepository.findByEmailIgnoreCase("lecturer@portal.local").orElseThrow();
			Lecturer lecturer = lecturerRepository.findById(lecturerUser.getId()).orElseThrow();

			User s1User = userRepository.findByEmailIgnoreCase("student@portal.local").orElseThrow();
			student1 = studentRepository.findById(s1User.getId()).orElseThrow();

			Role studentRole = roleRepository.findByCode("STUDENT").orElseThrow();
			User s2User = userRepository.save(new User(student2Email, passwordEncoder.encode("Portal@123"),
					"Trần Sinh Viên 2", null, AccountStatus.ACTIVE, studentRole));
			student2 = studentRepository.save(new Student(s2User, "SV2-" + suffix, "CNTT", "K67"));
			extraStudentIds.add(s2User.getId());

			User s3User = userRepository.save(new User(outsiderEmail, passwordEncoder.encode("Portal@123"),
					"Lê Ngoài Lớp", null, AccountStatus.ACTIVE, studentRole));
			outsiderStudent = studentRepository.save(new Student(s3User, "SV3-" + suffix, "CNTT", "K67"));
			extraStudentIds.add(s3User.getId());

			CourseClass cls = new CourseClass("IT3100-G-" + suffix, "IT3100", "OOAD Group", "20252", lecturer,
					"EXT-G-" + suffix);
			cls.enrollStudent(student1);
			cls.enrollStudent(student2);
			courseClass = courseClassRepository.save(cls);

			User enterpriseUser = userRepository.findByEmailIgnoreCase("enterprise@portal.local").orElseThrow();
			Enterprise enterprise = enterpriseRepository.findById(enterpriseUser.getId()).orElseThrow();

			requirement = requirementRepository.save(new Requirement(enterprise, "Đề tài nhóm " + suffix, "Mô tả",
					"Mục tiêu", "Java", "Web", RequirementStatus.PUBLISHED, Instant.now().plusSeconds(86400 * 10),
					Instant.now().plusSeconds(86400 * 60)));
			reception = receptionRepository
					.save(new RequirementReception(requirement, lecturer, Instant.now(), "Nhận lớp"));
			assignment = assignmentRepository
					.save(new Assignment(courseClass, reception, "Bài tập nhóm " + suffix, null, 1, 3, 3));
		});
	}

	@AfterEach
	void tearDown() {
		invitationRepository.deleteAll();
		memberRepository.deleteAll();
		studentGroupRepository.deleteAll();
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
		notificationRecordRepository.deleteAll();
		auditLogRepository.deleteAll();
		for (Long uid : extraStudentIds) {
			studentRepository.deleteById(uid);
			userRepository.deleteById(uid);
		}
	}

	@Test
	void fullGroupLifecycleCreateInviteAcceptTransferLeaveAndDisband() throws Exception {
		String s1Token = loginAndGetAccessToken("student@portal.local", "Portal@123");
		String s2Token = loginAndGetAccessToken(student2Email, "Portal@123");

		// 1. Student 1 creates a group -> 201
		String createBody = objectMapper
				.writeValueAsString(Map.of("assignmentId", assignment.getId(), "name", "Nhóm Tiên Phong"));
		MvcResult createRes = mockMvc
				.perform(post("/api/v1/groups").header("Authorization", "Bearer " + s1Token)
						.contentType(MediaType.APPLICATION_JSON).content(createBody))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.leaderUserId").value(student1.getUserId()))
				.andExpect(jsonPath("$.data.memberCount").value(1)).andReturn();
		long groupId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();

		// 2. Student 1 invites Student 2 -> 201 + Kafka GROUP_INVITATION_SENT
		String inviteBody = objectMapper
				.writeValueAsString(Map.of("invitedStudentId", student2.getUserId(), "expiresInHours", 48));
		MvcResult invRes = mockMvc
				.perform(post("/api/v1/groups/" + groupId + "/invitations").header("Authorization", "Bearer " + s1Token)
						.contentType(MediaType.APPLICATION_JSON).content(inviteBody))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("INVITATION_PENDING"))
				.andReturn();
		long invitationId = objectMapper.readTree(invRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();

		assertThat(notificationBroker.getPublishedEvents())
				.anyMatch(ev -> ev.eventType() == NotificationEventType.GROUP_INVITATION_SENT
						&& ev.recipientUserId().equals(student2.getUserId()));

		// 3. Student 2 lists pending invitations and accepts -> 200 + Kafka
		// GROUP_INVITATION_RESPONDED
		mockMvc.perform(get("/api/v1/groups/invitations/me").header("Authorization", "Bearer " + s2Token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1));

		String acceptBody = objectMapper.writeValueAsString(Map.of("decision", "ACCEPTED"));
		mockMvc.perform(patch("/api/v1/groups/invitations/" + invitationId + "/respond")
				.header("Authorization", "Bearer " + s2Token).contentType(MediaType.APPLICATION_JSON)
				.content(acceptBody)).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACCEPTED"));

		assertThat(notificationBroker.getPublishedEvents())
				.anyMatch(ev -> ev.eventType() == NotificationEventType.GROUP_INVITATION_RESPONDED
						&& ev.recipientUserId().equals(student1.getUserId()));

		// 4. Student 1 cannot leave or disband while still leader with 2 members -> 409
		mockMvc.perform(
				delete("/api/v1/groups/" + groupId + "/members/me").header("Authorization", "Bearer " + s1Token))
				.andExpect(status().isConflict());
		mockMvc.perform(delete("/api/v1/groups/" + groupId).header("Authorization", "Bearer " + s1Token))
				.andExpect(status().isConflict());

		// 5. Student 1 transfers leadership to Student 2 -> 200
		String transferBody = objectMapper.writeValueAsString(Map.of("newLeaderStudentId", student2.getUserId()));
		mockMvc.perform(patch("/api/v1/groups/" + groupId + "/leader").header("Authorization", "Bearer " + s1Token)
				.contentType(MediaType.APPLICATION_JSON).content(transferBody)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.leaderUserId").value(student2.getUserId()));

		// 6. Student 1 (now regular member) leaves -> 200
		mockMvc.perform(
				delete("/api/v1/groups/" + groupId + "/members/me").header("Authorization", "Bearer " + s1Token))
				.andExpect(status().isOk());

		// 7. Student 2 (sole remaining leader) disbands group -> 200 DISBANDED
		mockMvc.perform(delete("/api/v1/groups/" + groupId).header("Authorization", "Bearer " + s2Token))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("DISBANDED"));
	}

	@Test
	void outsiderStudentAndLecturerAreForbiddenFromCreatingGroups() throws Exception {
		String outsiderToken = loginAndGetAccessToken(outsiderEmail, "Portal@123");
		String lecturerToken = loginAndGetAccessToken("lecturer@portal.local", "Portal@123");
		String body = objectMapper.writeValueAsString(Map.of("assignmentId", assignment.getId(), "name", "Nhóm Chui"));

		mockMvc.perform(post("/api/v1/groups").header("Authorization", "Bearer " + outsiderToken)
				.contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/groups").header("Authorization", "Bearer " + lecturerToken)
				.contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
	}

	private String loginAndGetAccessToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult res = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("accessToken").asText();
	}
}
