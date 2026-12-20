package com.ooad.portal.application.academicintegration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end integration tests for academic semester synchronization, re-sync
 * preservation of assignments and student groups, invalid semester rejection,
 * and RBAC enforcement (SON-15, UC19).
 *
 * @author @Sonsiunhan
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcademicDataSyncIntegrationTests {

	private static final List<String> SYNCED_CLASS_CODES = List.of("IT3100-251-01", "IT4082-251-01");
	private static final List<String> SYNCED_NEW_LECTURER_CODES = List.of("GV002");
	private static final List<String> SYNCED_NEW_STUDENT_CODES = List.of("SV002", "SV003");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private CourseClassRepository courseClassRepository;

	@Autowired
	private LecturerRepository lecturerRepository;

	@Autowired
	private StudentRepository studentRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private EnterpriseRepository enterpriseRepository;

	@Autowired
	private RequirementRepository requirementRepository;

	@Autowired
	private RequirementReceptionRepository receptionRepository;

	@Autowired
	private AssignmentRepository assignmentRepository;

	@Autowired
	private StudentGroupRepository studentGroupRepository;

	@Autowired
	private StudentGroupMemberRepository studentGroupMemberRepository;

	@Autowired
	private AuditLogRepository auditLogRepository;

	private Long createdGroupId;
	private Long createdAssignmentId;
	private Long createdReceptionId;
	private Long createdRequirementId;

	@AfterEach
	void tearDown() {
		auditLogRepository.deleteAll();
		if (createdGroupId != null) {
			studentGroupMemberRepository.deleteAll();
			studentGroupRepository.deleteById(createdGroupId);
			createdGroupId = null;
		}
		if (createdAssignmentId != null) {
			assignmentRepository.deleteById(createdAssignmentId);
			createdAssignmentId = null;
		}
		if (createdReceptionId != null) {
			receptionRepository.deleteById(createdReceptionId);
			createdReceptionId = null;
		}
		if (createdRequirementId != null) {
			requirementRepository.deleteById(createdRequirementId);
			createdRequirementId = null;
		}
		for (String classCode : SYNCED_CLASS_CODES) {
			courseClassRepository.findByClassCode(classCode).ifPresent(courseClassRepository::delete);
		}
		for (String studentCode : SYNCED_NEW_STUDENT_CODES) {
			studentRepository.findByStudentCode(studentCode).ifPresent(s -> {
				Long uid = s.getUserId();
				studentRepository.deleteById(uid);
				userRepository.deleteById(uid);
			});
		}
		for (String lecturerCode : SYNCED_NEW_LECTURER_CODES) {
			lecturerRepository.findByLecturerCode(lecturerCode).ifPresent(l -> {
				Long uid = l.getUserId();
				lecturerRepository.deleteById(uid);
				userRepository.deleteById(uid);
			});
		}
	}

	@Test
	void adminSyncsSemesterAndResyncPreservesExistingAssignmentsAndGroups() throws Exception {
		String adminToken = loginAndGetToken("admin@portal.local", "Portal@123");

		// 1. Initial sync of 2025-2026-HK1
		mockMvc.perform(post("/api/v1/admin/academic-sync").header("Authorization", "Bearer " + adminToken)
				.param("semester", "2025-2026-HK1")).andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.semester").value("2025-2026-HK1"))
				.andExpect(jsonPath("$.data.status").value("SUCCESS"))
				.andExpect(jsonPath("$.data.lecturersUpdated").value(1))
				.andExpect(jsonPath("$.data.lecturersCreated").value(1))
				.andExpect(jsonPath("$.data.studentsUpdated").value(1))
				.andExpect(jsonPath("$.data.studentsCreated").value(2))
				.andExpect(jsonPath("$.data.classesCreated").value(2))
				.andExpect(jsonPath("$.data.classesUpdated").value(0))
				.andExpect(jsonPath("$.data.enrollmentsAdded").value(4));

		CourseClass syncedClass = courseClassRepository
				.findWithStudentsById(courseClassRepository.findByClassCode("IT3100-251-01").orElseThrow().getId())
				.orElseThrow();
		assertThat(syncedClass.getStudents()).hasSize(2);

		// 2. Attach an Assignment and StudentGroup to the synced class
		Enterprise enterprise = enterpriseRepository.findAll().get(0);
		Lecturer gv1 = lecturerRepository.findByLecturerCode("GV001").orElseThrow();
		Student sv1 = studentRepository.findByStudentCode("SV001").orElseThrow();
		Requirement req = requirementRepository
				.save(new Requirement(enterprise, "Đề tài bảo toàn khi re-sync", "Mô tả ngắn", "Mục tiêu", "Java",
						"Web", RequirementStatus.PUBLISHED, Instant.now(), Instant.now().plusSeconds(86400 * 30)));
		createdRequirementId = req.getId();
		RequirementReception reception = receptionRepository
				.save(new RequirementReception(req, gv1, Instant.now(), "Tiếp nhận lớp"));
		createdReceptionId = reception.getId();
		Assignment assignment = assignmentRepository
				.save(new Assignment(syncedClass, reception, "Bài tập bảo toàn", "Hướng dẫn", 1, 5, 3));
		createdAssignmentId = assignment.getId();
		StudentGroup group = studentGroupRepository.save(new StudentGroup(assignment, "Nhóm Bảo Toàn", sv1));
		createdGroupId = group.getId();
		studentGroupMemberRepository.save(new StudentGroupMember(group, sv1, Instant.now()));

		// 3. Re-sync the same semester: idempotent update, ZERO loss of
		// assignment/group
		mockMvc.perform(post("/api/v1/admin/academic-sync").header("Authorization", "Bearer " + adminToken)
				.param("semester", "2025-2026-HK1")).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.lecturersCreated").value(0))
				.andExpect(jsonPath("$.data.lecturersUpdated").value(2))
				.andExpect(jsonPath("$.data.studentsCreated").value(0))
				.andExpect(jsonPath("$.data.studentsUpdated").value(3))
				.andExpect(jsonPath("$.data.classesCreated").value(0))
				.andExpect(jsonPath("$.data.classesUpdated").value(2))
				.andExpect(jsonPath("$.data.enrollmentsAdded").value(0));

		assertThat(assignmentRepository.findById(createdAssignmentId)).isPresent();
		assertThat(studentGroupRepository.findById(createdGroupId)).isPresent();

		// 4. Semesters and history endpoints return expected data
		mockMvc.perform(get("/api/v1/admin/academic-sync/semesters").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(3));
		mockMvc.perform(get("/api/v1/admin/academic-sync/history").header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data[0].semester").value("2025-2026-HK1"));
	}

	@Test
	void unknownSemesterFailsWithoutModifyingDatabase() throws Exception {
		String adminToken = loginAndGetToken("admin@portal.local", "Portal@123");
		long classesBefore = courseClassRepository.count();
		long lecturersBefore = lecturerRepository.count();
		long studentsBefore = studentRepository.count();

		mockMvc.perform(post("/api/v1/admin/academic-sync").header("Authorization", "Bearer " + adminToken)
				.param("semester", "2099-INVALID")).andExpect(status().isNotFound());

		assertThat(courseClassRepository.count()).isEqualTo(classesBefore);
		assertThat(lecturerRepository.count()).isEqualTo(lecturersBefore);
		assertThat(studentRepository.count()).isEqualTo(studentsBefore);
	}

	@Test
	void nonAdminCannotTriggerAcademicSync() throws Exception {
		String lecturerToken = loginAndGetToken("lecturer@portal.local", "Portal@123");

		mockMvc.perform(post("/api/v1/admin/academic-sync").header("Authorization", "Bearer " + lecturerToken)
				.param("semester", "2025-2026-HK1")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/admin/academic-sync/semesters").header("Authorization", "Bearer " + lecturerToken))
				.andExpect(status().isForbidden());
	}

	private String loginAndGetToken(String email, String password) throws Exception {
		MvcResult res = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email":"%s","password":"%s"}
				""".formatted(email, password))).andExpect(status().isOk()).andReturn();
		JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
		return root.path("data").path("accessToken").asText();
	}
}
