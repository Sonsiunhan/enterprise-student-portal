package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.dto.request.SaveAcceptanceRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SaveGradeRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AcceptanceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentMilestoneResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.EnterpriseSubmissionResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GradeResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerGroupResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerGroupResponse.ReviewedSubmission;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneEvaluationResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneProgressResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.SubmissionResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.evaluation.AcademicEvaluation;
import com.ooad.portal.domain.evaluation.EnterpriseAcceptance;
import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.evaluation.AcademicEvaluationRepository;
import com.ooad.portal.persistence.repository.evaluation.EnterpriseAcceptanceRepository;
import com.ooad.portal.persistence.repository.projectexecution.MilestoneProgressRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SubmissionEvaluationService {
	private final SubmissionRepository submissions;
	private final MilestoneRepository milestones;
	private final EnterpriseAcceptanceRepository acceptances;
	private final StudentGroupMemberRepository members;
	private final AssignmentMilestoneRepository assignmentMilestones;
	private final AcademicEvaluationRepository grades;
	private final StudentGroupRepository groups;
	private final MilestoneProgressRepository progress;
	private final INotificationService notifications;

	SubmissionEvaluationService(SubmissionRepository submissions, MilestoneRepository milestones,
			EnterpriseAcceptanceRepository acceptances, StudentGroupMemberRepository members,
			AssignmentMilestoneRepository assignmentMilestones, AcademicEvaluationRepository grades,
			StudentGroupRepository groups, MilestoneProgressRepository progress, INotificationService notifications) {
		this.assignmentMilestones = assignmentMilestones;
		this.grades = grades;
		this.groups = groups;
		this.progress = progress;
		this.submissions = submissions;
		this.milestones = milestones;
		this.acceptances = acceptances;
		this.members = members;
		this.notifications = notifications;
	}

	@Transactional(readOnly = true)
	List<EnterpriseSubmissionResponse> getEnterpriseSubmissions(Long userId, Long milestoneId) {
		var milestone = milestones.findById(milestoneId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy mốc dự án"));
		requireOwner(userId, milestone.getRequirement().getEnterprise().getUserId());
		var latest = submissions.findLatestForEnterprise(milestoneId, userId);
		if (latest.isEmpty())
			return List.of();
		var decisions = acceptances.findBySubmissionIdIn(latest.stream().map(Submission::getId).toList()).stream()
				.collect(Collectors.toMap(a -> a.getSubmission().getId(), AcceptanceResponse::from));
		return latest.stream().map(s -> new EnterpriseSubmissionResponse(s.getGroup().getName(),
				SubmissionResponse.from(s), decisions.get(s.getId()))).toList();
	}

	@Transactional
	AcceptanceResponse saveAcceptance(Long userId, Long submissionId, SaveAcceptanceRequest request) {
		Submission submission = lockSubmission(submissionId);
		var enterprise = submission.getAssignmentMilestone().getAssignment().getReception().getRequirement()
				.getEnterprise();
		requireOwner(userId, enterprise.getUserId());
		Instant now = Instant.now();
		var decision = acceptances.findBySubmissionId(submissionId).map(existing -> {
			existing.updateAcceptance(request.status(), request.feedback(), now);
			return existing;
		}).orElseGet(() -> new EnterpriseAcceptance(submission, enterprise, request.status(), request.feedback(), now));
		acceptances.save(decision);
		notifyGroup(submission, NotificationEventType.ACCEPTANCE_RECORDED, "Kết quả nghiệm thu",
				"Trạng thái nghiệm thu: " + decision.getStatus());
		return AcceptanceResponse.from(decision);
	}

	private Submission lockSubmission(Long id) {
		var submission = submissions.findForEvaluationById(id)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bài nộp"));
		requireOwner(submission.getGroup().getAssignment().getId(),
				submission.getAssignmentMilestone().getAssignment().getId());
		return submission;
	}

	private void requireOwner(Long actual, Long expected) {
		if (!expected.equals(actual))
			throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền đánh giá bài nộp này");
	}

	private void notifyGroup(Submission submission, NotificationEventType type, String title, String message) {
		for (var member : members.findWithStudentByGroupIdOrderByJoinedAtAsc(submission.getGroup().getId())) {
			var user = member.getStudent().getUser();
			notifications.send(new NotificationCommand(user.getId(), user.getEmail(), type, NotificationChannel.IN_APP,
					title + ": " + submission.getAssignmentMilestone().getTitle(), message, "SUBMISSION",
					submission.getId()));
		}
	}

	@Transactional(readOnly = true)
	List<LecturerGroupResponse> getLecturerSubmissions(Long userId, Long milestoneId) {
		var milestone = assignmentMilestones.findWithAssignmentDetailsById(milestoneId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy mốc bài tập lớp"));
		var assignment = milestone.getAssignment();
		requireOwner(userId, assignment.getCourseClass().getLecturer().getUserId());
		var updates = progress.findByAssignmentMilestoneId(milestoneId).stream()
				.collect(Collectors.toMap(p -> p.getGroup().getId(), MilestoneProgressResponse::from));
		var scores = grades.findBySubmissionAssignmentMilestoneId(milestoneId).stream()
				.collect(Collectors.toMap(e -> e.getSubmission().getId(), GradeResponse::from));
		var versions = submissions.findByAssignmentMilestoneIdOrderByVersionNumberDesc(milestoneId).stream()
				.collect(Collectors.groupingBy(s -> s.getGroup().getId(),
						Collectors.mapping(
								s -> new ReviewedSubmission(SubmissionResponse.from(s), scores.get(s.getId())),
								Collectors.toList())));
		return groups.findByAssignmentIdOrderByNameAsc(assignment.getId()).stream()
				.filter(g -> g.getStatus() == GroupStatus.ACTIVE).map(g -> new LecturerGroupResponse(g.getId(),
						g.getName(), updates.get(g.getId()), versions.getOrDefault(g.getId(), List.of())))
				.toList();
	}

	@Transactional
	GradeResponse saveGrade(Long userId, Long submissionId, SaveGradeRequest request) {
		var submission = lockSubmission(submissionId);
		var lecturer = submission.getAssignmentMilestone().getAssignment().getCourseClass().getLecturer();
		requireOwner(userId, lecturer.getUserId());
		var grade = grades.findForUpdateBySubmissionId(submissionId).map(existing -> {
			requireOwner(userId, existing.getLecturer().getUserId());
			if (existing.isPublished()) {
				throw new BusinessException(ErrorCode.CONFLICT, "Không thể sửa điểm đã công bố");
			}
			existing.updateDraft(request.score(), request.comment());
			return existing;
		}).orElseGet(() -> new AcademicEvaluation(submission, lecturer, request.score(), request.comment()));
		return GradeResponse.from(grades.save(grade));
	}

	@Transactional
	GradeResponse publishGrade(Long userId, Long evaluationId) {
		var grade = grades.findForPublicationById(evaluationId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy điểm đánh giá"));
		var submission = grade.getSubmission();
		requireOwner(userId,
				submission.getAssignmentMilestone().getAssignment().getCourseClass().getLecturer().getUserId());
		requireOwner(userId, grade.getLecturer().getUserId());
		if (!grade.isPublished()) {
			grade.publish(Instant.now());
			notifyGroup(submission, NotificationEventType.GRADE_PUBLISHED, "Công bố điểm",
					"Giảng viên đã công bố điểm bài nộp của nhóm.");
		}
		return GradeResponse.from(grade);
	}

	@Transactional(readOnly = true)
	List<MilestoneEvaluationResponse> getGroupEvaluations(Long userId, Long groupId) {
		if (!members.existsByGroupIdAndStudentUserId(groupId, userId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không phải thành viên nhóm này");
		}
		var group = groups.findById(groupId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy nhóm"));
		var academic = getAcademicResults(groupId);
		var enterprise = getAcceptanceResults(groupId);
		return assignmentMilestones.findByAssignmentIdOrderByOrderIndexAsc(group.getAssignment().getId()).stream()
				.map(m -> new MilestoneEvaluationResponse(AssignmentMilestoneResponse.from(m),
						academic.getOrDefault(m.getId(), List.of()), enterprise.getOrDefault(m.getId(), List.of())))
				.toList();
	}

	private Map<Long, List<GradeResponse>> getAcademicResults(Long groupId) {
		return grades.findBySubmissionGroupIdAndPublishedTrue(groupId).stream()
				.sorted(Comparator.comparingInt((AcademicEvaluation e) -> e.getSubmission().getVersionNumber())
						.reversed())
				.collect(Collectors.groupingBy(e -> e.getSubmission().getAssignmentMilestone().getId(),
						Collectors.mapping(GradeResponse::from, Collectors.toList())));
	}

	private Map<Long, List<AcceptanceResponse>> getAcceptanceResults(Long groupId) {
		return acceptances.findBySubmissionGroupId(groupId).stream()
				.sorted(Comparator.comparingInt((EnterpriseAcceptance e) -> e.getSubmission().getVersionNumber())
						.reversed())
				.collect(Collectors.groupingBy(e -> e.getSubmission().getAssignmentMilestone().getId(),
						Collectors.mapping(AcceptanceResponse::from, Collectors.toList())));
	}
}
