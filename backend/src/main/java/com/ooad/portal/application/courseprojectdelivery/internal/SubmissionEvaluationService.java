package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.dto.request.SaveAcceptanceRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AcceptanceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.EnterpriseSubmissionResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.SubmissionResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.evaluation.EnterpriseAcceptance;
import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.evaluation.EnterpriseAcceptanceRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SubmissionEvaluationService {
	private final SubmissionRepository submissions;
	private final MilestoneRepository milestones;
	private final EnterpriseAcceptanceRepository acceptances;
	private final StudentGroupMemberRepository members;
	private final INotificationService notifications;

	SubmissionEvaluationService(SubmissionRepository submissions, MilestoneRepository milestones,
			EnterpriseAcceptanceRepository acceptances, StudentGroupMemberRepository members,
			INotificationService notifications) {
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
}
