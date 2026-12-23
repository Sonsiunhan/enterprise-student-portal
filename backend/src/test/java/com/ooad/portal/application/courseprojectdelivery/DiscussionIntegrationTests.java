package com.ooad.portal.application.courseprojectdelivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentEvent;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentResponse;
import com.ooad.portal.application.courseprojectdelivery.internal.discussion.InMemoryDiscussionEventBroker;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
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
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.communication.CommentRepository;
import com.ooad.portal.persistence.repository.communication.DiscussionChannelRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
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
 * End-to-end integration tests for UC15 4-channel role-scoped discussions,
 * Persist-before-Publish sequence ordering, afterSequence reconnect replay,
 * soft-delete moderation, and Kafka event emission (SON-13).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DiscussionIntegrationTests {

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
	private DiscussionChannelRepository channelRepository;

	@Autowired
	private CommentRepository commentRepository;

	@Autowired
	private InMemoryDiscussionEventBroker discussionEventBroker;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private TransactionTemplate transactionTemplate;

	private String classmateOutsideGroupEmail;
	private Long extraStudentId;
	private CourseClass courseClass;
	private Requirement requirement;
	private RequirementReception reception;
	private Assignment assignment;
	private StudentGroup group;

	@BeforeEach
	void setUp() {
		discussionEventBroker.clear();
		extraStudentId = null;
		String suffix = UUID.randomUUID().toString().substring(0, 6);
		classmateOutsideGroupEmail = "classmate-" + suffix + "@portal.local";

		transactionTemplate.executeWithoutResult(status -> {
			User lecturerUser = userRepository.findByEmailIgnoreCase("lecturer@portal.local").orElseThrow();
			Lecturer lecturer = lecturerRepository.findById(lecturerUser.getId()).orElseThrow();

			User s1User = userRepository.findByEmailIgnoreCase("student@portal.local").orElseThrow();
			Student s1 = studentRepository.findById(s1User.getId()).orElseThrow();

			Role studentRole = roleRepository.findByCode("STUDENT").orElseThrow();
			User s2User = userRepository.save(new User(classmateOutsideGroupEmail, passwordEncoder.encode("Portal@123"),
					"Bạn Cùng Lớp", null, AccountStatus.ACTIVE, studentRole));
			Student s2 = studentRepository.save(new Student(s2User, "SV-C-" + suffix, "CNTT", "K67"));
			extraStudentId = s2User.getId();

			CourseClass cls = new CourseClass("IT3100-D-" + suffix, "IT3100", "OOAD Chat", "20252", lecturer,
					"EXT-D-" + suffix);
			cls.enrollStudent(s1);
			cls.enrollStudent(s2);
			courseClass = courseClassRepository.save(cls);

			User enterpriseUser = userRepository.findByEmailIgnoreCase("enterprise@portal.local").orElseThrow();
			Enterprise enterprise = enterpriseRepository.findById(enterpriseUser.getId()).orElseThrow();

			requirement = requirementRepository.save(new Requirement(enterprise, "Đề tài thảo luận " + suffix, "Mô tả",
					"Mục tiêu", "Java", "Web", RequirementStatus.PUBLISHED, Instant.now().plusSeconds(86400 * 10),
					Instant.now().plusSeconds(86400 * 60)));
			reception = receptionRepository
					.save(new RequirementReception(requirement, lecturer, Instant.now(), "Nhận lớp"));
			assignment = assignmentRepository
					.save(new Assignment(courseClass, reception, "Bài tập thảo luận " + suffix, null, 1, 5, 3));
			group = studentGroupRepository.save(new StudentGroup(assignment, "Nhóm Thảo Luận " + suffix, s1));
			memberRepository.save(new StudentGroupMember(group, s1, Instant.now()));
		});
	}

	@AfterEach
	void tearDown() {
		commentRepository.deleteAll();
		channelRepository.deleteAll();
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
		if (extraStudentId != null) {
			auditLogRepository.deleteAll();
			studentRepository.deleteById(extraStudentId);
			userRepository.deleteById(extraStudentId);
		}
	}

	@Test
	void fourChannelAccessControlPersistBeforePublishReplayAndModerationFlow() throws Exception {
		String lecturerToken = loginAndGetAccessToken("lecturer@portal.local", "Portal@123");
		String enterpriseToken = loginAndGetAccessToken("enterprise@portal.local", "Portal@123");
		String s1Token = loginAndGetAccessToken("student@portal.local", "Portal@123");
		String s2Token = loginAndGetAccessToken(classmateOutsideGroupEmail, "Portal@123");

		// 1. ENTERPRISE_LECTURER: enterprise & lecturer allowed, student forbidden
		String entLecBody = objectMapper
				.writeValueAsString(Map.of("channelType", "ENTERPRISE_LECTURER", "targetId", requirement.getId()));
		mockMvc.perform(post("/api/v1/discussions/channels").header("Authorization", "Bearer " + enterpriseToken)
				.contentType(MediaType.APPLICATION_JSON).content(entLecBody)).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/discussions/channels").header("Authorization", "Bearer " + s1Token)
				.contentType(MediaType.APPLICATION_JSON).content(entLecBody)).andExpect(status().isForbidden());

		// 2. LECTURER_CLASS: lecturer & enrolled students allowed, enterprise forbidden
		String lecClsBody = objectMapper
				.writeValueAsString(Map.of("channelType", "LECTURER_CLASS", "targetId", assignment.getId()));
		mockMvc.perform(post("/api/v1/discussions/channels").header("Authorization", "Bearer " + s2Token)
				.contentType(MediaType.APPLICATION_JSON).content(lecClsBody)).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/discussions/channels").header("Authorization", "Bearer " + enterpriseToken)
				.contentType(MediaType.APPLICATION_JSON).content(lecClsBody)).andExpect(status().isForbidden());

		// 3. GROUP_INTERNAL: s1 allowed, s2 (not in group) forbidden
		String grpInternalBody = objectMapper
				.writeValueAsString(Map.of("channelType", "GROUP_INTERNAL", "targetId", group.getId()));
		mockMvc.perform(post("/api/v1/discussions/channels").header("Authorization", "Bearer " + s1Token)
				.contentType(MediaType.APPLICATION_JSON).content(grpInternalBody)).andExpect(status().isOk());
		mockMvc.perform(post("/api/v1/discussions/channels").header("Authorization", "Bearer " + s2Token)
				.contentType(MediaType.APPLICATION_JSON).content(grpInternalBody)).andExpect(status().isForbidden());

		// 4. PROJECT_TRILATERAL: s1, lecturer & enterprise all allowed; s2 forbidden
		String triBody = objectMapper
				.writeValueAsString(Map.of("channelType", "PROJECT_TRILATERAL", "targetId", group.getId()));
		MvcResult triRes = mockMvc
				.perform(post("/api/v1/discussions/channels").header("Authorization", "Bearer " + s1Token)
						.contentType(MediaType.APPLICATION_JSON).content(triBody))
				.andExpect(status().isOk()).andReturn();
		long triChannelId = objectMapper.readTree(triRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();

		mockMvc.perform(post("/api/v1/discussions/channels").header("Authorization", "Bearer " + s2Token)
				.contentType(MediaType.APPLICATION_JSON).content(triBody)).andExpect(status().isForbidden());

		// Post 3 comments in sequence (student -> lecturer -> enterprise)
		mockMvc.perform(post("/api/v1/discussions/channels/" + triChannelId + "/comments")
				.header("Authorization", "Bearer " + s1Token).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("content", "Em chào thầy và doanh nghiệp"))))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.sequenceNumber").value(1));

		MvcResult c2Res = mockMvc
				.perform(post("/api/v1/discussions/channels/" + triChannelId + "/comments")
						.header("Authorization", "Bearer " + enterpriseToken).contentType(MediaType.APPLICATION_JSON)
						.content(objectMapper.writeValueAsString(Map.of("content", "Bình luận cần ẩn"))))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.sequenceNumber").value(2)).andReturn();
		long comment2Id = objectMapper.readTree(c2Res.getResponse().getContentAsString()).path("data").path("id")
				.asLong();

		mockMvc.perform(post("/api/v1/discussions/channels/" + triChannelId + "/comments")
				.header("Authorization", "Bearer " + lecturerToken).contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(Map.of("content", "Các em bám sát mốc 1 nhé"))))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.sequenceNumber").value(3));

		// Verify Kafka events emitted in order
		assertThat(discussionEventBroker.getPublishedEvents()).hasSize(3)
				.allMatch(ev -> DiscussionCommentEvent.EVENT_COMMENT_CREATED.equals(ev.eventType()));

		// 5. Reconnect replay with afterSequence=1 returns only sequence #2 and #3
		mockMvc.perform(get("/api/v1/discussions/channels/" + triChannelId + "/comments?afterSequence=1")
				.header("Authorization", "Bearer " + s1Token)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items.length()").value(2))
				.andExpect(jsonPath("$.data.items[0].sequenceNumber").value(2))
				.andExpect(jsonPath("$.data.items[1].sequenceNumber").value(3));

		// 6. Moderation: student forbidden (403), lecturer succeeds (200) + masks
		// content + emits MODERATED event
		String modBody = objectMapper.writeValueAsString(Map.of("reason", "Nội dung không phù hợp"));
		mockMvc.perform(patch("/api/v1/discussions/comments/" + comment2Id + "/moderate")
				.header("Authorization", "Bearer " + s1Token).contentType(MediaType.APPLICATION_JSON).content(modBody))
				.andExpect(status().isForbidden());

		mockMvc.perform(patch("/api/v1/discussions/comments/" + comment2Id + "/moderate")
				.header("Authorization", "Bearer " + lecturerToken).contentType(MediaType.APPLICATION_JSON)
				.content(modBody)).andExpect(status().isOk()).andExpect(jsonPath("$.data.deleted").value(true))
				.andExpect(jsonPath("$.data.content").value(DiscussionCommentResponse.MODERATED_CONTENT_PLACEHOLDER));

		assertThat(discussionEventBroker.getPublishedEvents())
				.anyMatch(ev -> DiscussionCommentEvent.EVENT_COMMENT_MODERATED.equals(ev.eventType())
						&& Long.valueOf(comment2Id).equals(ev.comment().id()));
	}

	private String loginAndGetAccessToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult res = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("accessToken").asText();
	}
}
