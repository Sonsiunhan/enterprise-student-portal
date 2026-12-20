package com.ooad.portal.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import com.ooad.portal.domain.communication.ChannelType;
import com.ooad.portal.domain.communication.Comment;
import com.ooad.portal.domain.communication.DiscussionChannel;
import com.ooad.portal.domain.evaluation.AcademicEvaluation;
import com.ooad.portal.domain.evaluation.AcceptanceStatus;
import com.ooad.portal.domain.evaluation.EnterpriseAcceptance;
import com.ooad.portal.domain.projectexecution.MilestoneProgress;
import com.ooad.portal.domain.projectexecution.ProgressStatus;
import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.config.JpaAuditingConfig;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.communication.CommentRepository;
import com.ooad.portal.persistence.repository.communication.DiscussionChannelRepository;
import com.ooad.portal.persistence.repository.evaluation.AcademicEvaluationRepository;
import com.ooad.portal.persistence.repository.evaluation.EnterpriseAcceptanceRepository;
import com.ooad.portal.persistence.repository.projectexecution.MilestoneProgressRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Slice tests verifying {@code Domain.ProjectExecution},
 * {@code Domain.Communication}, and {@code Domain.Evaluation} repositories.
 *
 * @author @Sonsiunhan
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class ExecutionCommunicationEvaluationRepositoryTests {

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private EnterpriseRepository enterpriseRepository;

	@Autowired
	private LecturerRepository lecturerRepository;

	@Autowired
	private StudentRepository studentRepository;

	@Autowired
	private FileMetadataRepository fileMetadataRepository;

	@Autowired
	private RequirementRepository requirementRepository;

	@Autowired
	private RequirementReceptionRepository receptionRepository;

	@Autowired
	private CourseClassRepository courseClassRepository;

	@Autowired
	private AssignmentRepository assignmentRepository;

	@Autowired
	private AssignmentMilestoneRepository assignmentMilestoneRepository;

	@Autowired
	private StudentGroupRepository studentGroupRepository;

	@Autowired
	private MilestoneProgressRepository milestoneProgressRepository;

	@Autowired
	private SubmissionRepository submissionRepository;

	@Autowired
	private DiscussionChannelRepository discussionChannelRepository;

	@Autowired
	private CommentRepository commentRepository;

	@Autowired
	private AcademicEvaluationRepository academicEvaluationRepository;

	@Autowired
	private EnterpriseAcceptanceRepository enterpriseAcceptanceRepository;

	@Test
	void persistsExecutionDiscussionAndPublishedOnlyEvaluations() {
		Role enterpriseRole = findOrCreateRole("ENTERPRISE", "Enterprise");
		Role lecturerRole = findOrCreateRole("LECTURER", "Lecturer");
		Role studentRole = findOrCreateRole("STUDENT", "Student");

		User enterpriseUser = userRepository.saveAndFlush(
				new User("ent-eval@test.local", "hash", "Ent Eval", null, AccountStatus.ACTIVE, enterpriseRole));
		Enterprise enterprise = enterpriseRepository
				.saveAndFlush(new Enterprise(enterpriseUser, "Eval Corp", "0107777771", "Rep E", null, "Desc", null));

		User lecturerUser = userRepository.saveAndFlush(
				new User("lec-eval@test.local", "hash", "Lec Eval", null, AccountStatus.ACTIVE, lecturerRole));
		Lecturer lecturer = lecturerRepository.saveAndFlush(new Lecturer(lecturerUser, "GV-E1", "SE", "TS."));

		User studentUser = userRepository.saveAndFlush(
				new User("sv-eval@test.local", "hash", "Stu Eval", null, AccountStatus.ACTIVE, studentRole));
		Student student = studentRepository.saveAndFlush(new Student(studentUser, "SV-E1", "SE", "K69"));

		Requirement req = requirementRepository.saveAndFlush(new Requirement(enterprise, "Smart Portal", "Obj", "Desc",
				"Web", "Java", RequirementStatus.PUBLISHED, null, null));
		RequirementReception reception = receptionRepository
				.saveAndFlush(new RequirementReception(req, lecturer, Instant.now(), null));
		CourseClass courseClass = courseClassRepository
				.saveAndFlush(new CourseClass("INT2204-E1", "INT2204", "OOAD", "2026-1", lecturer, null));
		Assignment assignment = assignmentRepository
				.saveAndFlush(new Assignment(courseClass, reception, "Term Project", null, 2, 5, 3));
		AssignmentMilestone milestone = assignmentMilestoneRepository.saveAndFlush(
				new AssignmentMilestone(assignment, null, "M1", "Report", 1, Instant.parse("2027-02-01T00:00:00Z"), 3));
		StudentGroup group = studentGroupRepository.saveAndFlush(new StudentGroup(assignment, "Group 1", student));

		// Progress & versioned submission with idempotency key
		MilestoneProgress progress = milestoneProgressRepository.saveAndFlush(
				new MilestoneProgress(group, milestone, 80, ProgressStatus.IN_PROGRESS, "Draft ready", student));
		assertThat(progress.getProgressPercent()).isEqualTo(80);

		FileMetadata deliverable = fileMetadataRepository
				.saveAndFlush(new FileMetadata("submissions/g1/m1-v1.zip", "portal-files", "deliverable-v1.zip",
						"application/zip", 204800L, "b".repeat(64), FilePurpose.SUBMISSION, studentUser));
		Submission v1 = submissionRepository.saveAndFlush(new Submission(group, milestone, 1, deliverable, student,
				"First release", "idem-key-001", Instant.now()));

		assertThat(submissionRepository.findByIdempotencyKey("idem-key-001")).isPresent();
		assertThat(submissionRepository.countByGroupIdAndAssignmentMilestoneId(group.getId(), milestone.getId()))
				.isEqualTo(1);

		// Discussion channel & moderated comment
		DiscussionChannel channel = discussionChannelRepository.saveAndFlush(
				new DiscussionChannel(ChannelType.PROJECT_TRILATERAL, req, assignment, group, "Group 1 Q&A"));
		Comment c1 = commentRepository.saveAndFlush(new Comment(channel, studentUser, "Question about API", 1L));
		c1.moderate(lecturerUser, "Off-topic", Instant.now());
		commentRepository.saveAndFlush(c1);

		assertThat(commentRepository.findByChannelIdOrderBySequenceNumberAsc(channel.getId(), PageRequest.of(0, 10))
				.getContent()).singleElement().extracting(Comment::isDeleted).isEqualTo(true);

		// Academic evaluation (published-only query) & Enterprise acceptance
		AcademicEvaluation eval = academicEvaluationRepository
				.saveAndFlush(new AcademicEvaluation(v1, lecturer, new BigDecimal("8.75"), "Good architecture"));
		assertThat(academicEvaluationRepository.findBySubmissionGroupIdAndPublishedTrue(group.getId())).isEmpty();

		eval.publish(Instant.now());
		academicEvaluationRepository.saveAndFlush(eval);
		assertThat(academicEvaluationRepository.findBySubmissionGroupIdAndPublishedTrue(group.getId())).hasSize(1);

		enterpriseAcceptanceRepository.saveAndFlush(new EnterpriseAcceptance(v1, enterprise, AcceptanceStatus.APPROVED,
				"Meets business requirements", Instant.now()));
		assertThat(enterpriseAcceptanceRepository.findBySubmissionGroupId(group.getId())).hasSize(1);

		// Duplicate idempotencyKey must be rejected (kept last so Session is not
		// flushed after exception)
		assertThatThrownBy(() -> submissionRepository.saveAndFlush(new Submission(group, milestone, 2, deliverable,
				student, "Duplicate retry", "idem-key-001", Instant.now())))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private Role findOrCreateRole(String code, String name) {
		return roleRepository.findByCode(code).orElseGet(() -> roleRepository.saveAndFlush(new Role(code, name, name)));
	}
}
