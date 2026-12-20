package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.IProjectWorkspace;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SubmitDeliverableRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateMilestoneProgressRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupMilestoneWorkspaceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneProgressResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.SubmissionResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.projectexecution.MilestoneProgress;
import com.ooad.portal.domain.projectexecution.ProgressStatus;
import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.persistence.repository.accountmanagement.StudentRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.projectexecution.MilestoneProgressRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling milestone progress updates and
 * leader-only versioned deliverable submissions with idempotency, deadline,
 * quota, and MinIO file verification (UC17). External callers MUST go through
 * {@link IProjectWorkspace}.
 *
 * @author @Sonsiunhan
 */
@Service
class SubmissionProgressService {

	private final StudentGroupRepository studentGroupRepository;
	private final StudentGroupMemberRepository memberRepository;
	private final AssignmentMilestoneRepository assignmentMilestoneRepository;
	private final MilestoneProgressRepository progressRepository;
	private final SubmissionRepository submissionRepository;
	private final FileMetadataRepository fileMetadataRepository;
	private final StudentRepository studentRepository;
	private final INotificationService notificationService;

	SubmissionProgressService(StudentGroupRepository studentGroupRepository,
			StudentGroupMemberRepository memberRepository, AssignmentMilestoneRepository assignmentMilestoneRepository,
			MilestoneProgressRepository progressRepository, SubmissionRepository submissionRepository,
			FileMetadataRepository fileMetadataRepository, StudentRepository studentRepository,
			INotificationService notificationService) {
		this.studentGroupRepository = studentGroupRepository;
		this.memberRepository = memberRepository;
		this.assignmentMilestoneRepository = assignmentMilestoneRepository;
		this.progressRepository = progressRepository;
		this.submissionRepository = submissionRepository;
		this.fileMetadataRepository = fileMetadataRepository;
		this.studentRepository = studentRepository;
		this.notificationService = notificationService;
	}

	@Transactional(readOnly = true)
	List<GroupMilestoneWorkspaceResponse> getGroupMilestones(Long requesterUserId, String requesterRoleCode,
			Long groupId) {
		StudentGroup group = studentGroupRepository.findWithWorkspaceDetailsById(groupId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy nhóm sinh viên"));

		ensureWorkspaceReadAccess(group, requesterUserId, requesterRoleCode);

		List<AssignmentMilestone> milestones = assignmentMilestoneRepository
				.findByAssignmentIdOrderByOrderIndexAsc(group.getAssignment().getId());
		Map<Long, MilestoneProgress> progressByMilestoneId = new HashMap<>();
		for (MilestoneProgress p : progressRepository.findWithUpdaterByGroupId(groupId)) {
			progressByMilestoneId.put(p.getAssignmentMilestone().getId(), p);
		}

		Instant now = Instant.now();
		return milestones.stream().map(milestone -> {
			List<Submission> submissions = submissionRepository
					.findWithDetailsByGroupIdAndAssignmentMilestoneIdOrderByVersionNumberDesc(groupId,
							milestone.getId());
			return GroupMilestoneWorkspaceResponse.from(milestone, progressByMilestoneId.get(milestone.getId()),
					submissions, now);
		}).toList();
	}

	/**
	 * Updates a group's completion percentage and note on an assignment milestone
	 * (UC17).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	MilestoneProgressResponse updateMilestoneProgress(Long studentUserId, Long milestoneId,
			UpdateMilestoneProgressRequest request) {
		AssignmentMilestone milestone = loadMilestoneWithAssignment(milestoneId);
		Assignment assignment = milestone.getAssignment();
		ensureAssignmentActive(assignment);

		StudentGroupMember membership = memberRepository
				.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(assignment.getId(), GroupStatus.ACTIVE,
						studentUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.FORBIDDEN,
						"Bạn chưa thuộc nhóm đang hoạt động nào trong bài tập này"));
		StudentGroup group = membership.getGroup();
		Student updater = studentRepository.findById(studentUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy hồ sơ sinh viên"));

		Instant now = Instant.now();
		boolean alreadySubmitted = submissionRepository.countByGroupIdAndAssignmentMilestoneId(group.getId(),
				milestoneId) > 0;
		ProgressStatus targetStatus;
		if (alreadySubmitted) {
			targetStatus = ProgressStatus.SUBMITTED;
		} else if (now.isAfter(milestone.getDueAt())) {
			targetStatus = ProgressStatus.OVERDUE;
		} else {
			targetStatus = ProgressStatus.IN_PROGRESS;
		}

		MilestoneProgress progress = progressRepository
				.findByGroupIdAndAssignmentMilestoneId(group.getId(), milestoneId)
				.orElseGet(() -> new MilestoneProgress(group, milestone, request.progressPercent(), targetStatus,
						trimToNull(request.note()), updater));
		progress.updateProgress(request.progressPercent(), targetStatus, trimToNull(request.note()), updater);
		MilestoneProgress saved = progressRepository.save(progress);
		return MilestoneProgressResponse.from(saved);
	}

	/**
	 * Submits a versioned deliverable file as the group leader with idempotency,
	 * deadline, quota, and MinIO file ownership checks, then notifies the lecturer
	 * and teammates via Kafka (UC17).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	SubmissionResponse submitDeliverable(Long studentUserId, Long milestoneId, SubmitDeliverableRequest request,
			String headerIdempotencyKey) {
		AssignmentMilestone milestone = loadMilestoneWithAssignment(milestoneId);
		Assignment assignment = milestone.getAssignment();
		ensureAssignmentActive(assignment);

		StudentGroupMember membership = memberRepository
				.findByGroupAssignmentIdAndGroupStatusAndStudentUserId(assignment.getId(), GroupStatus.ACTIVE,
						studentUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.FORBIDDEN,
						"Bạn chưa thuộc nhóm đang hoạt động nào trong bài tập này"));
		StudentGroup group = membership.getGroup();

		if (!group.getLeader().getUserId().equals(studentUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Chỉ trưởng nhóm mới có quyền nộp sản phẩm theo mốc");
		}

		String resolvedIdempotencyKey = resolveIdempotencyKey(request.idempotencyKey(), headerIdempotencyKey);
		if (resolvedIdempotencyKey != null) {
			Optional<Submission> existingOpt = submissionRepository
					.findWithDetailsByIdempotencyKey(resolvedIdempotencyKey);
			if (existingOpt.isPresent()) {
				Submission existing = existingOpt.get();
				if (existing.getGroup().getId().equals(group.getId())
						&& existing.getAssignmentMilestone().getId().equals(milestoneId)) {
					return SubmissionResponse.from(existing);
				}
				throw new BusinessException(ErrorCode.CONFLICT,
						"Khóa chống trùng (idempotencyKey) đã được sử dụng cho bài nộp khác");
			}
		}

		Instant now = Instant.now();
		if (now.isAfter(milestone.getDueAt())) {
			throw new BusinessException(ErrorCode.CONFLICT, "Mốc bài tập đã quá hạn nộp bài");
		}

		long existingCount = submissionRepository.countByGroupIdAndAssignmentMilestoneId(group.getId(), milestoneId);
		if (existingCount >= milestone.getMaxSubmissions()) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Nhóm đã sử dụng hết số lượt nộp tối đa (" + milestone.getMaxSubmissions() + ") cho mốc này");
		}

		FileMetadata file = fileMetadataRepository.findById(request.fileId()).orElseThrow(
				() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tệp sản phẩm đã tải lên"));
		if (file.getFilePurpose() != FilePurpose.SUBMISSION) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Tệp đính kèm không đúng mục đích nộp bài (yêu cầu SUBMISSION)");
		}
		if (file.getUploadedBy() == null || !file.getUploadedBy().getId().equals(studentUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Bạn không có quyền sử dụng tệp do tài khoản khác tải lên");
		}

		Student leader = studentRepository.findById(studentUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy hồ sơ sinh viên"));

		int nextVersion = (int) existingCount + 1;
		Submission saved = submissionRepository.save(new Submission(group, milestone, nextVersion, file, leader,
				trimToNull(request.note()), resolvedIdempotencyKey, now));

		MilestoneProgress progress = progressRepository
				.findByGroupIdAndAssignmentMilestoneId(group.getId(), milestoneId)
				.orElseGet(() -> new MilestoneProgress(group, milestone, 100, ProgressStatus.SUBMITTED,
						trimToNull(request.note()), leader));
		progress.updateProgress(100, ProgressStatus.SUBMITTED, trimToNull(request.note()), leader);
		progressRepository.save(progress);

		notifySubmissionUploaded(group, milestone, saved);
		return SubmissionResponse.from(saved);
	}

	private AssignmentMilestone loadMilestoneWithAssignment(Long milestoneId) {
		return assignmentMilestoneRepository.findWithAssignmentDetailsById(milestoneId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy mốc bài tập"));
	}

	private void ensureAssignmentActive(Assignment assignment) {
		if (assignment.getStatus() != AssignmentStatus.ACTIVE) {
			throw new BusinessException(ErrorCode.CONFLICT, "Bài tập lớp học phần hiện không còn hoạt động");
		}
	}

	private void ensureWorkspaceReadAccess(StudentGroup group, Long requesterUserId, String requesterRoleCode) {
		if ("ADMIN".equals(requesterRoleCode)) {
			return;
		}
		if (memberRepository.existsByGroupIdAndStudentUserId(group.getId(), requesterUserId)) {
			return;
		}
		if (group.getAssignment().getCourseClass().getLecturer().getUserId().equals(requesterUserId)) {
			return;
		}
		if (group.getAssignment().getReception().getRequirement().getEnterprise().getUserId().equals(requesterUserId)) {
			return;
		}
		throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền xem tiến độ và bài nộp của nhóm này");
	}

	private void notifySubmissionUploaded(StudentGroup group, AssignmentMilestone milestone, Submission submission) {
		List<NotificationCommand> commands = new ArrayList<>();
		String title = "Nhóm " + group.getName() + " đã nộp phiên bản v" + submission.getVersionNumber() + " - "
				+ milestone.getTitle();
		String content = "Trưởng nhóm " + submission.getSubmittedBy().getUser().getFullName() + " của nhóm \""
				+ group.getName() + "\" vừa nộp phiên bản v" + submission.getVersionNumber() + " cho mốc \""
				+ milestone.getTitle() + "\" (tệp: " + submission.getFile().getOriginalFilename() + ").";

		User lecturerUser = milestone.getAssignment().getCourseClass().getLecturer().getUser();
		commands.add(new NotificationCommand(lecturerUser.getId(), lecturerUser.getEmail(),
				NotificationEventType.SUBMISSION_UPLOADED, NotificationChannel.BOTH, title, content, "SUBMISSION",
				submission.getId()));

		for (StudentGroupMember member : memberRepository.findWithStudentByGroupIdOrderByJoinedAtAsc(group.getId())) {
			User memberUser = member.getStudent().getUser();
			if (!memberUser.getId().equals(submission.getSubmittedBy().getUserId())) {
				commands.add(new NotificationCommand(memberUser.getId(), memberUser.getEmail(),
						NotificationEventType.SUBMISSION_UPLOADED, NotificationChannel.IN_APP, title, content,
						"SUBMISSION", submission.getId()));
			}
		}

		notificationService.sendBatch(commands);
	}

	private String resolveIdempotencyKey(String bodyKey, String headerKey) {
		String cleanBody = trimToNull(bodyKey);
		if (cleanBody != null) {
			return cleanBody;
		}
		return trimToNull(headerKey);
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
