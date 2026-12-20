package com.ooad.portal.application.courseprojectdelivery;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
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
 * End-to-end MockMvc integration tests verifying UC11 requirement search/detail
 * and UC12 multi-lecturer reception + assignment-guarded cancellation
 * ({@code HIEU-04}).
 *
 * @author Hieu
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SearchAndReceiveRequirementIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private EnterpriseRepository enterpriseRepository;

	@Autowired
	private LecturerRepository lecturerRepository;

	@Autowired
	private RequirementRepository requirementRepository;

	@Autowired
	private MilestoneRepository milestoneRepository;

	@Autowired
	private RequirementReceptionRepository receptionRepository;

	@Autowired
	private CourseClassRepository courseClassRepository;

	@Autowired
	private AssignmentRepository assignmentRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Test
	void enforcesLecturerAuthoritiesOnSearchAndReceiveEndpoints() throws Exception {
		mockMvc.perform(get("/api/v1/requirements")).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/v1/requirements/1/receive")).andExpect(status().isUnauthorized());

		String studentToken = loginAndGetAccessToken("student@portal.local", "Portal@123");
		mockMvc.perform(get("/api/v1/requirements").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/requirements/1/receive").header("Authorization", "Bearer " + studentToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void lecturerSearchesPublishedRequirementsAllowsMultiLecturerReceptionAndBlocksCancelAfterAssignment()
			throws Exception {
		User entUser = userRepository.findByEmailIgnoreCase("enterprise@portal.local").orElseThrow();
		Enterprise enterprise = enterpriseRepository.findById(entUser.getId()).orElseThrow();

		Requirement publishedReq = requirementRepository.save(new Requirement(enterprise,
				"Nền tảng Phân tích Dữ liệu Bán lẻ", "Dự báo doanh thu", "Xây dựng dashboard và pipeline ETL",
				"Data Science", "Python, Spark", RequirementStatus.PUBLISHED, Instant.now().plus(15, ChronoUnit.DAYS),
				Instant.now().plus(75, ChronoUnit.DAYS)));
		milestoneRepository.save(new Milestone(publishedReq, "Mốc 1: Thiết kế Pipeline", "Tài liệu kiến trúc", 1, 14));
		milestoneRepository.save(new Milestone(publishedReq, "Mốc 2: Dashboard BI", "Ứng dụng demo", 2, 45));

		Requirement draftReq = requirementRepository.save(new Requirement(enterprise, "Dự án Nháp Nội bộ", null,
				"Chưa công bố", "Data Science", "Java", RequirementStatus.DRAFT, null, null));

		// Create a second lecturer inside a single transaction (@MapsId requires
		// managed User)
		Role lecturerRole = roleRepository.findByCode("LECTURER").orElseThrow();
		Lecturer secondLecturer = transactionTemplate.execute(status -> {
			User savedUser = userRepository
					.save(new User("lecturer2.test@portal.local", passwordEncoder.encode("Portal@123"),
							"TS. Giảng Viên Thứ Hai", "0900000099", AccountStatus.ACTIVE, lecturerRole));
			return lecturerRepository.save(new Lecturer(savedUser, "GV_TEST_02", "Khoa CNTT", "TS."));
		});
		Long secondLecturerUserId = secondLecturer.getUserId();

		CourseClass savedClass = null;
		Assignment savedAssignment = null;

		try {
			String lecturer1Token = loginAndGetAccessToken("lecturer@portal.local", "Portal@123");
			String lecturer2Token = loginAndGetAccessToken("lecturer2.test@portal.local", "Portal@123");

			// Search filters ONLY PUBLISHED requirements (draft is hidden)
			mockMvc.perform(get("/api/v1/requirements").header("Authorization", "Bearer " + lecturer1Token)
					.param("keyword", "Bán lẻ").param("domainTag", "Data Science")
					.param("enterpriseId", enterprise.getUserId().toString())).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.totalElements").value(1))
					.andExpect(jsonPath("$.data.items[0].id").value(publishedReq.getId()))
					.andExpect(jsonPath("$.data.items[0].receivedByCurrentLecturer").value(false));

			// Draft detail is hidden with 404
			mockMvc.perform(
					get("/api/v1/requirements/" + draftReq.getId()).header("Authorization", "Bearer " + lecturer1Token))
					.andExpect(status().isNotFound());

			// Published detail returns ordered template milestones
			mockMvc.perform(get("/api/v1/requirements/" + publishedReq.getId()).header("Authorization",
					"Bearer " + lecturer1Token)).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.title").value("Nền tảng Phân tích Dữ liệu Bán lẻ"))
					.andExpect(jsonPath("$.data.milestones.length()").value(2));

			// Lecturer 1 receives requirement -> 201 Created
			String receiveBody = objectMapper.writeValueAsString(Map.of("notes", "Đề tài tốt cho lớp OOAD"));
			mockMvc.perform(post("/api/v1/requirements/" + publishedReq.getId() + "/receive")
					.header("Authorization", "Bearer " + lecturer1Token).contentType(MediaType.APPLICATION_JSON)
					.content(receiveBody)).andExpect(status().isCreated())
					.andExpect(jsonPath("$.data.requirementId").value(publishedReq.getId()));

			// Duplicate receive by Lecturer 1 -> 409 CONFLICT
			mockMvc.perform(post("/api/v1/requirements/" + publishedReq.getId() + "/receive").header("Authorization",
					"Bearer " + lecturer1Token)).andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("CONFLICT"));

			// Distinct Lecturer 2 ALSO receives the same requirement -> 201 Created (P1-05)
			mockMvc.perform(post("/api/v1/requirements/" + publishedReq.getId() + "/receive").header("Authorization",
					"Bearer " + lecturer2Token)).andExpect(status().isCreated());

			// Lecturer 2 cancels reception cleanly (not assigned to any class) -> 200 OK
			mockMvc.perform(delete("/api/v1/requirements/" + publishedReq.getId() + "/receive").header("Authorization",
					"Bearer " + lecturer2Token)).andExpect(status().isOk());

			// Assign Lecturer 1's reception to a CourseClass -> cancelReception must now
			// block with 409 CONFLICT
			User lecturer1User = userRepository.findByEmailIgnoreCase("lecturer@portal.local").orElseThrow();
			Lecturer lecturer1 = lecturerRepository.findById(lecturer1User.getId()).orElseThrow();
			RequirementReception l1Reception = receptionRepository
					.findByRequirementIdAndLecturerUserId(publishedReq.getId(), lecturer1.getUserId()).orElseThrow();

			savedClass = courseClassRepository.save(new CourseClass("INT3306_TEST", "INT3306",
					"Phát triển ứng dụng Web", "2026-1", lecturer1, "EXT_01"));
			savedAssignment = assignmentRepository
					.save(new Assignment(savedClass, l1Reception, "Bài tập lớn", "Hướng dẫn", 3, 5, 3));

			mockMvc.perform(get("/api/v1/requirements/received").header("Authorization", "Bearer " + lecturer1Token))
					.andExpect(status().isOk()).andExpect(jsonPath("$.data[0].assignedToClass").value(true));

			mockMvc.perform(delete("/api/v1/requirements/" + publishedReq.getId() + "/receive").header("Authorization",
					"Bearer " + lecturer1Token)).andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("CONFLICT"));
		} finally {
			if (savedAssignment != null) {
				assignmentRepository.delete(savedAssignment);
			}
			if (savedClass != null) {
				courseClassRepository.delete(savedClass);
			}
			receptionRepository.deleteAll();
			milestoneRepository
					.deleteAll(milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(publishedReq.getId()));
			requirementRepository.delete(publishedReq);
			requirementRepository.delete(draftReq);
			lecturerRepository.deleteById(secondLecturerUserId);
			userRepository.deleteById(secondLecturerUserId);
		}
	}

	private String loginAndGetAccessToken(String email, String password) throws Exception {
		String body = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
		MvcResult result = mockMvc
				.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk()).andReturn();
		JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
		return root.path("data").path("accessToken").asText();
	}
}
