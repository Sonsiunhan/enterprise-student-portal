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
import com.ooad.portal.domain.classandgroup.GroupInvitation;
import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.InvitationStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.requirementmanagement.Milestone;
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
import com.ooad.portal.persistence.repository.classandgroup.GroupInvitationRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

/**
 * Slice tests verifying {@code Domain.RequirementManagement} and
 * {@code Domain.ClassAndGroup} entities, constraints, and repositories.
 *
 * @author @Sonsiunhan
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class RequirementAndClassRepositoryTests {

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
	private AssignmentMilestoneRepository assignmentMilestoneRepository;

	@Autowired
	private StudentGroupRepository studentGroupRepository;

	@Autowired
	private StudentGroupMemberRepository studentGroupMemberRepository;

	@Autowired
	private GroupInvitationRepository groupInvitationRepository;

	@Test
	void supportsMultipleLecturersAdoptingSameRequirementWhileBlockingDuplicates() {
		Role enterpriseRole = findOrCreateRole("ENTERPRISE", "Enterprise");
		Role lecturerRole = findOrCreateRole("LECTURER", "Lecturer");

		Enterprise enterprise = enterpriseRepository.saveAndFlush(new Enterprise(
				userRepository.saveAndFlush(
						new User("ent-req@test.local", "hash", "Ent", null, AccountStatus.ACTIVE, enterpriseRole)),
				"Ent Req Co", "0105555551", "Rep A", "https://ent.local", "Desc", null));

		Lecturer lec1 = lecturerRepository.saveAndFlush(new Lecturer(
				userRepository.saveAndFlush(
						new User("lec1@test.local", "hash", "Lec 1", null, AccountStatus.ACTIVE, lecturerRole)),
				"GV-T1", "SE", "TS."));
		Lecturer lec2 = lecturerRepository.saveAndFlush(new Lecturer(
				userRepository.saveAndFlush(
						new User("lec2@test.local", "hash", "Lec 2", null, AccountStatus.ACTIVE, lecturerRole)),
				"GV-T2", "SE", "ThS."));

		Requirement req = requirementRepository.saveAndFlush(new Requirement(enterprise, "AI Invoice Reconciliation",
				"Automate checks", "Full problem statement", "AI", "Java, Next.js", RequirementStatus.PUBLISHED,
				Instant.parse("2026-12-30T00:00:00Z"), Instant.parse("2027-03-01T00:00:00Z")));

		milestoneRepository.saveAndFlush(new Milestone(req, "M1: SRS & Architecture", "Upload design doc", 1, 14));

		Instant now = Instant.parse("2026-12-19T12:00:00Z");
		receptionRepository.saveAndFlush(new RequirementReception(req, lec1, now, "Adopted for class 1"));
		receptionRepository.saveAndFlush(new RequirementReception(req, lec2, now, "Adopted for class 2"));

		assertThat(receptionRepository.existsByRequirementIdAndLecturerUserId(req.getId(), lec1.getUserId())).isTrue();
		assertThat(receptionRepository.existsByRequirementIdAndLecturerUserId(req.getId(), lec2.getUserId())).isTrue();

		assertThatThrownBy(
				() -> receptionRepository.saveAndFlush(new RequirementReception(req, lec1, now, "Duplicate")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void clonesClassMilestonesAndManagesGroupsAndInvitations() {
		Role enterpriseRole = findOrCreateRole("ENTERPRISE", "Enterprise");
		Role lecturerRole = findOrCreateRole("LECTURER", "Lecturer");
		Role studentRole = findOrCreateRole("STUDENT", "Student");

		Enterprise enterprise = enterpriseRepository.saveAndFlush(new Enterprise(
				userRepository.saveAndFlush(
						new User("ent-cls@test.local", "hash", "Ent2", null, AccountStatus.ACTIVE, enterpriseRole)),
				"Ent Cls Co", "0105555552", "Rep B", null, "Desc", null));
		Lecturer lecturer = lecturerRepository.saveAndFlush(new Lecturer(
				userRepository.saveAndFlush(
						new User("lec-cls@test.local", "hash", "Lec Cls", null, AccountStatus.ACTIVE, lecturerRole)),
				"GV-T3", "SE", "TS."));
		Student leader = studentRepository.saveAndFlush(new Student(
				userRepository.saveAndFlush(
						new User("sv-lead@test.local", "hash", "Leader", null, AccountStatus.ACTIVE, studentRole)),
				"SV-T1", "SE", "K69"));
		Student member = studentRepository.saveAndFlush(new Student(
				userRepository.saveAndFlush(
						new User("sv-mem@test.local", "hash", "Member", null, AccountStatus.ACTIVE, studentRole)),
				"SV-T2", "SE", "K69"));

		Requirement req = requirementRepository.saveAndFlush(new Requirement(enterprise, "Portal Project", "Obj",
				"Desc", "Web", "Spring", RequirementStatus.PUBLISHED, null, null));
		Milestone template = milestoneRepository.saveAndFlush(new Milestone(req, "M1", "Spec", 1, 14));
		RequirementReception reception = receptionRepository
				.saveAndFlush(new RequirementReception(req, lecturer, Instant.now(), null));

		CourseClass courseClass = new CourseClass("INT2204-1", "INT2204", "OOAD", "2026-1", lecturer, "EXT-001");
		courseClass.enrollStudent(leader);
		courseClass.enrollStudent(member);
		courseClass = courseClassRepository.saveAndFlush(courseClass);

		Assignment assignment = assignmentRepository
				.saveAndFlush(new Assignment(courseClass, reception, "OOAD Term Project", "Follow rubric", 2, 5, 3));
		Instant dueAt = Instant.parse("2027-01-15T16:59:59Z");
		AssignmentMilestone classMilestone = assignmentMilestoneRepository
				.saveAndFlush(new AssignmentMilestone(assignment, template, "M1 (Class 1)", "Spec PDF", 1, dueAt, 3));

		Instant extendedDue = dueAt.plusSeconds(86400 * 3L);
		classMilestone.extendDeadline(extendedDue);
		assignmentMilestoneRepository.saveAndFlush(classMilestone);

		assertThat(assignmentMilestoneRepository.findByAssignmentIdOrderByOrderIndexAsc(assignment.getId()))
				.singleElement().extracting(AssignmentMilestone::getDueAt).isEqualTo(extendedDue);
		assertThat(template.getDueOffsetDays()).isEqualTo(14);

		StudentGroup group = studentGroupRepository.saveAndFlush(new StudentGroup(assignment, "Team Alpha", leader));
		studentGroupMemberRepository.saveAndFlush(new StudentGroupMember(group, leader, Instant.now()));

		GroupInvitation invitation = groupInvitationRepository
				.saveAndFlush(new GroupInvitation(group, member, leader, Instant.now().plusSeconds(86400)));
		assertThat(groupInvitationRepository.findByInvitedStudentUserIdAndStatus(member.getUserId(),
				InvitationStatus.INVITATION_PENDING)).hasSize(1);

		invitation.respond(InvitationStatus.ACCEPTED, Instant.now());
		groupInvitationRepository.saveAndFlush(invitation);
		studentGroupMemberRepository.saveAndFlush(new StudentGroupMember(group, member, Instant.now()));

		assertThat(studentGroupMemberRepository.findByGroupId(group.getId())).hasSize(2);
		group.transferLeadership(member);
		studentGroupRepository.saveAndFlush(group);
		assertThat(group.getLeader().getUserId()).isEqualTo(member.getUserId());
		assertThat(group.getStatus()).isEqualTo(GroupStatus.ACTIVE);
	}

	private Role findOrCreateRole(String code, String name) {
		return roleRepository.findByCode(code).orElseGet(() -> roleRepository.saveAndFlush(new Role(code, name, name)));
	}
}
