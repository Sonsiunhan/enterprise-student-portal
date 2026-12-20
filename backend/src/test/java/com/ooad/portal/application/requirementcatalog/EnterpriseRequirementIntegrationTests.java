package com.ooad.portal.application.requirementcatalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.persistence.repository.services.NotificationRecordRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end MockMvc integration tests verifying UC09 enterprise requirement
 * and template milestone CRUD, {@code DRAFT -> PUBLISHED -> CLOSED}
 * transitions, lecturer notification on changes, and reception-guarded deletion
 * ({@code HIEU-03}).
 *
 * @author Hieu
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EnterpriseRequirementIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private LecturerRepository lecturerRepository;

	@Autowired
	private RequirementRepository requirementRepository;

	@Autowired
	private RequirementReceptionRepository receptionRepository;

	@Autowired
	private NotificationRecordRepository notificationRepository;

	@Test
	void enforcesRequirementManageAuthorityOnEnterpriseRequirementEndpoints() throws Exception {
		mockMvc.perform(get("/api/v1/enterprise/requirements")).andExpect(status().isUnauthorized());

		String lecturerToken = loginAndGetAccessToken("lecturer@portal.local", "Portal@123");
		mockMvc.perform(get("/api/v1/enterprise/requirements").header("Authorization", "Bearer " + lecturerToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void enterpriseCreatesListsUpdatesTransitionsNotifiesLecturersAndEnforcesDeleteGuard() throws Exception {
		String enterpriseToken = loginAndGetAccessToken("enterprise@portal.local", "Portal@123");
		User lecturerUser = userRepository.findByEmailIgnoreCase("lecturer@portal.local").orElseThrow();
		Lecturer lecturer = lecturerRepository.findById(lecturerUser.getId()).orElseThrow();

		Instant regDeadline = Instant.now().plus(14, ChronoUnit.DAYS);
		Instant overallDeadline = Instant.now().plus(60, ChronoUnit.DAYS);

		String createPayload = objectMapper.writeValueAsString(
				Map.of("title", "Hệ thống Quản lý Kho Thông minh", "objective", "Tối ưu tồn kho thời gian thực",
						"description", "Xây dựng phân hệ theo dõi nhập xuất kho và dự báo nhu cầu", "domainTag",
						"Logistics", "techStack", "Spring Boot, Next.js, PostgreSQL", "registrationDeadline",
						regDeadline.toString(), "overallDeadline", overallDeadline.toString(), "milestones",
						List.of(Map.of("title", "Mốc 1: Phân tích & Thiết kế", "deliverableDescription",
								"Tài liệu SRS & ERD", "orderIndex", 1, "dueOffsetDays", 14),
								Map.of("title", "Mốc 2: MVP Backend & Frontend", "deliverableDescription",
										"Source code & Docker", "orderIndex", 2, "dueOffsetDays", 45))));

		MvcResult createRes = mockMvc
				.perform(post("/api/v1/enterprise/requirements").header("Authorization", "Bearer " + enterpriseToken)
						.contentType(MediaType.APPLICATION_JSON).content(createPayload))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("DRAFT"))
				.andExpect(jsonPath("$.data.milestones.length()").value(2)).andReturn();

		Long requirementId = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data").path("id")
				.asLong();
		RequirementReception savedReception = null;

		try {
			// List enterprise's own requirements
			mockMvc.perform(get("/api/v1/enterprise/requirements").header("Authorization", "Bearer " + enterpriseToken)
					.param("status", "DRAFT")).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.totalElements").value(1))
					.andExpect(jsonPath("$.data.items[0].id").value(requirementId));

			// Transition DRAFT -> PUBLISHED
			String publishPayload = objectMapper.writeValueAsString(Map.of("status", "PUBLISHED"));
			mockMvc.perform(patch("/api/v1/enterprise/requirements/" + requirementId + "/status")
					.header("Authorization", "Bearer " + enterpriseToken).contentType(MediaType.APPLICATION_JSON)
					.content(publishPayload)).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.status").value("PUBLISHED"));

			// Simulate a lecturer having received this requirement
			Requirement reqEntity = requirementRepository.findById(requirementId).orElseThrow();
			savedReception = receptionRepository
					.save(new RequirementReception(reqEntity, lecturer, Instant.now(), "Nhận cho lớp OOAD"));

			long unreadBefore = notificationRepository.countByRecipientUserIdAndReadFalse(lecturerUser.getId());

			// Update requirement & milestones -> triggers notification to receiving
			// lecturer
			String updatePayload = objectMapper.writeValueAsString(Map.of("title",
					"Hệ thống Quản lý Kho Thông minh (Bản cập nhật)", "objective", "Tối ưu tồn kho AI", "description",
					"Bổ sung module cảnh báo tồn kho tối thiểu", "domainTag", "Logistics", "techStack",
					"Spring Boot, Next.js", "milestones", List.of(Map.of("title", "Mốc 1: SRS cập nhật",
							"deliverableDescription", "SRS v2", "orderIndex", 1, "dueOffsetDays", 10))));

			mockMvc.perform(put("/api/v1/enterprise/requirements/" + requirementId)
					.header("Authorization", "Bearer " + enterpriseToken).contentType(MediaType.APPLICATION_JSON)
					.content(updatePayload)).andExpect(status().isOk())
					.andExpect(jsonPath("$.data.title").value("Hệ thống Quản lý Kho Thông minh (Bản cập nhật)"))
					.andExpect(jsonPath("$.data.hasReceptions").value(true))
					.andExpect(jsonPath("$.data.milestones.length()").value(1));

			long unreadAfterUpdate = notificationRepository.countByRecipientUserIdAndReadFalse(lecturerUser.getId());
			assertThat(unreadAfterUpdate).isGreaterThan(unreadBefore);

			// Delete blocked with 409 CONFLICT while lecturer reception exists
			mockMvc.perform(delete("/api/v1/enterprise/requirements/" + requirementId).header("Authorization",
					"Bearer " + enterpriseToken)).andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("CONFLICT"));

			// Remove reception, then delete succeeds cleanly
			receptionRepository.delete(savedReception);
			savedReception = null;

			mockMvc.perform(delete("/api/v1/enterprise/requirements/" + requirementId).header("Authorization",
					"Bearer " + enterpriseToken)).andExpect(status().isOk())
					.andExpect(jsonPath("$.success").value(true));
			assertThat(requirementRepository.findById(requirementId)).isEmpty();
		} finally {
			if (savedReception != null) {
				receptionRepository.delete(savedReception);
			}
			notificationRepository.deleteAll();
			if (requirementRepository.existsById(requirementId)) {
				requirementRepository.deleteById(requirementId);
			}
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
