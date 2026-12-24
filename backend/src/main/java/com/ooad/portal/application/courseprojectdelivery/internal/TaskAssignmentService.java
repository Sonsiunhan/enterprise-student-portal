package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignTaskRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignmentMilestoneItemRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateAssignmentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerClassResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling lecturer class listing, task
 * assignment with independent milestone cloning, assignment updates, safe
 * cancellation, and student notifications (UC13, P1-06). External callers MUST
 * go through {@link ICourseDelivery}.
 *
 * @author @Sonsiunhan
 */
@Service
class TaskAssignmentService {

	private static final long DEFAULT_MILESTONE_STEP_DAYS = 14L;

	private final CourseClassRepository courseClassRepository;
	private final RequirementReceptionRepository receptionRepository;
	private final MilestoneRepository milestoneRepository;
	private final AssignmentRepository assignmentRepository;
	private final AssignmentMilestoneRepository assignmentMilestoneRepository;
	private final SubmissionRepository submissionRepository;
	private final INotificationService notificationService;

	TaskAssignmentService(CourseClassRepository courseClassRepository,
			RequirementReceptionRepository receptionRepository, MilestoneRepository milestoneRepository,
			AssignmentRepository assignmentRepository, AssignmentMilestoneRepository assignmentMilestoneRepository,
			SubmissionRepository submissionRepository, INotificationService notificationService) {
		this.courseClassRepository = courseClassRepository;
		this.receptionRepository = receptionRepository;
		this.milestoneRepository = milestoneRepository;
		this.assignmentRepository = assignmentRepository;
		this.assignmentMilestoneRepository = assignmentMilestoneRepository;
		this.submissionRepository = submissionRepository;
		this.notificationService = notificationService;
	}

	@Transactional(readOnly = true)
	List<LecturerClassResponse> listLecturerClasses(Long lecturerUserId) {
		return courseClassRepository.findWithStudentsByLecturerUserIdOrderBySemesterDescClassCodeAsc(lecturerUserId)
				.stream().map(courseClass -> {
					long activeCount = assignmentRepository.countByCourseClassIdAndStatus(courseClass.getId(),
							AssignmentStatus.ACTIVE);
					return LecturerClassResponse.from(courseClass, activeCount);
				}).toList();
	}

	@Transactional(readOnly = true)
	List<AssignmentResponse> listLecturerAssignments(Long lecturerUserId, Long courseClassId, AssignmentStatus status) {
		return assignmentRepository.findByLecturerAndFilters(lecturerUserId, courseClassId, status).stream()
				.map(this::toAssignmentResponse).toList();
	}

	@Transactional(readOnly = true)
	AssignmentResponse getLecturerAssignment(Long lecturerUserId, Long assignmentId) {
		Assignment assignment = loadOwnedAssignment(lecturerUserId, assignmentId);
		return toAssignmentResponse(assignment);
	}

	@Transactional(readOnly = true)
	List<AssignmentResponse> listStudentAssignments(Long studentUserId) {
		return assignmentRepository.findByEnrolledStudent(studentUserId).stream().map(this::toAssignmentResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	List<AssignmentResponse> listEnterpriseAssignments(Long enterpriseUserId) {
		return assignmentRepository.findByEnterprise(enterpriseUserId).stream().map(this::toAssignmentResponse)
				.toList();
	}

	/**
	 * Assigns an adopted requirement to a course class owned by the lecturer,
	 * clones source milestones into class-specific {@link AssignmentMilestone}
	 * records, and notifies enrolled students via Kafka (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	AssignmentResponse assignTask(Long lecturerUserId, AssignTaskRequest request) {
		validateGroupSizeBounds(request.minGroupSize(), request.maxGroupSize());

		CourseClass courseClass = courseClassRepository.findWithStudentsById(request.courseClassId())
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy lớp học phần"));
		if (!courseClass.getLecturer().getUserId().equals(lecturerUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Bạn không có quyền giao bài tập cho lớp học phần của giảng viên khác");
		}

		RequirementReception reception = receptionRepository.findWithDetailsById(request.receptionId()).orElseThrow(
				() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bản ghi tiếp nhận yêu cầu"));
		if (!reception.getLecturer().getUserId().equals(lecturerUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Bạn không có quyền sử dụng bản ghi tiếp nhận yêu cầu của giảng viên khác");
		}

		if (assignmentRepository.existsByCourseClassIdAndReceptionIdAndStatus(courseClass.getId(), reception.getId(),
				AssignmentStatus.ACTIVE)) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Yêu cầu dự án này đã được giao và đang hoạt động trên lớp học phần");
		}

		Requirement requirement = reception.getRequirement();
		List<Milestone> sourceMilestones = milestoneRepository
				.findByRequirementIdOrderByOrderIndexAsc(requirement.getId());

		Assignment assignment = assignmentRepository
				.save(new Assignment(courseClass, reception, request.title().trim(), trimToNull(request.instructions()),
						request.minGroupSize(), request.maxGroupSize(), request.maxSubmissionsPerMilestone()));

		List<AssignmentMilestone> classMilestones = buildInitialClassMilestones(assignment, requirement,
				sourceMilestones, request.milestones(), request.maxSubmissionsPerMilestone(), Instant.now());
		List<AssignmentMilestone> savedMilestones = assignmentMilestoneRepository.saveAll(classMilestones);

		notifyClassStudents(courseClass, assignment,
				"Bài tập dự án mới cho lớp " + courseClass.getClassCode() + ": " + assignment.getTitle(),
				"Giảng viên vừa giao bài tập dự án \"" + assignment.getTitle() + "\" cho lớp học phần "
						+ courseClass.getClassCode() + " (" + courseClass.getCourseName()
						+ "). Vui lòng xem chi tiết các mốc thực hiện và lập nhóm theo quy định.");

		return AssignmentResponse.from(assignment, savedMilestones, false);
	}

	/**
	 * Updates an active assignment's rules and optionally synchronizes its
	 * class-specific milestones without modifying source enterprise milestones
	 * (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	AssignmentResponse updateAssignment(Long lecturerUserId, Long assignmentId, UpdateAssignmentRequest request) {
		Assignment assignment = loadOwnedAssignment(lecturerUserId, assignmentId);
		if (assignment.getStatus() == AssignmentStatus.CANCELLED) {
			throw new BusinessException(ErrorCode.CONFLICT, "Không thể cập nhật bài tập đã bị hủy");
		}

		validateGroupSizeBounds(request.minGroupSize(), request.maxGroupSize());
		if (assignment.isGroupLocked() && (request.minGroupSize() != assignment.getMinGroupSize()
				|| request.maxGroupSize() != assignment.getMaxGroupSize())) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Không thể thay đổi quy mô nhóm vì danh sách nhóm của bài tập đã bị khóa");
		}

		assignment.updateDetails(request.title().trim(), trimToNull(request.instructions()), request.minGroupSize(),
				request.maxGroupSize(), request.maxSubmissionsPerMilestone());
		Assignment savedAssignment = assignmentRepository.save(assignment);

		boolean hasSubmissions = submissionRepository.existsByAssignmentMilestoneAssignmentId(assignmentId);
		List<AssignmentMilestone> milestones;
		if (request.milestones() != null) {
			List<AssignmentMilestoneItemRequest> sortedInputs = validateAndSortMilestoneItems(request.milestones());
			List<AssignmentMilestone> existing = assignmentMilestoneRepository
					.findByAssignmentIdOrderByOrderIndexAsc(assignmentId);
			if (hasSubmissions && sortedInputs.size() < existing.size()) {
				throw new BusinessException(ErrorCode.CONFLICT,
						"Không thể xóa bớt mốc bài tập khi lớp đã có nhóm nộp bài");
			}
			Map<Long, Milestone> sourceById = indexSourceMilestones(
					savedAssignment.getReception().getRequirement().getId());
			milestones = syncClassMilestones(savedAssignment, existing, sortedInputs, sourceById,
					request.maxSubmissionsPerMilestone());
		} else {
			milestones = assignmentMilestoneRepository.findByAssignmentIdOrderByOrderIndexAsc(assignmentId);
		}

		return AssignmentResponse.from(savedAssignment, milestones, hasSubmissions);
	}

	/**
	 * Cancels an active assignment only if no student group has submitted any
	 * deliverable, then notifies enrolled students (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	AssignmentResponse cancelAssignment(Long lecturerUserId, Long assignmentId) {
		Assignment assignment = loadOwnedAssignment(lecturerUserId, assignmentId);
		if (assignment.getStatus() == AssignmentStatus.CANCELLED) {
			throw new BusinessException(ErrorCode.CONFLICT, "Bài tập này đã được hủy trước đó");
		}
		if (submissionRepository.existsByAssignmentMilestoneAssignmentId(assignmentId)) {
			throw new BusinessException(ErrorCode.CONFLICT, "Không thể hủy bài tập vì đã có nhóm sinh viên nộp bài");
		}

		assignment.cancel();
		Assignment savedAssignment = assignmentRepository.save(assignment);
		List<AssignmentMilestone> milestones = assignmentMilestoneRepository
				.findByAssignmentIdOrderByOrderIndexAsc(assignmentId);

		CourseClass courseClass = savedAssignment.getCourseClass();
		notifyClassStudents(courseClass, savedAssignment,
				"Hủy bài tập dự án lớp " + courseClass.getClassCode() + ": " + savedAssignment.getTitle(),
				"Giảng viên đã hủy bài tập dự án \"" + savedAssignment.getTitle() + "\" trên lớp học phần "
						+ courseClass.getClassCode() + ".");

		return AssignmentResponse.from(savedAssignment, milestones, false);
	}

	private Assignment loadOwnedAssignment(Long lecturerUserId, Long assignmentId) {
		Assignment assignment = assignmentRepository.findWithDetailsById(assignmentId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bài tập lớp học phần"));
		if (!assignment.getCourseClass().getLecturer().getUserId().equals(lecturerUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Bạn không có quyền thao tác trên bài tập của giảng viên khác");
		}
		return assignment;
	}

	private void validateGroupSizeBounds(int minGroupSize, int maxGroupSize) {
		if (minGroupSize < 1 || maxGroupSize < minGroupSize) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Quy mô nhóm không hợp lệ (yêu cầu 1 <= minGroupSize <= maxGroupSize)");
		}
	}

	private List<AssignmentMilestone> buildInitialClassMilestones(Assignment assignment, Requirement requirement,
			List<Milestone> sourceMilestones, List<AssignmentMilestoneItemRequest> customMilestones,
			int defaultMaxSubmissions, Instant now) {
		if (customMilestones != null && !customMilestones.isEmpty()) {
			List<AssignmentMilestoneItemRequest> sortedInputs = validateAndSortMilestoneItems(customMilestones);
			Map<Long, Milestone> sourceById = new HashMap<>();
			for (Milestone source : sourceMilestones) {
				sourceById.put(source.getId(), source);
			}
			List<AssignmentMilestone> result = new ArrayList<>(sortedInputs.size());
			for (AssignmentMilestoneItemRequest item : sortedInputs) {
				Milestone linkedSource = resolveSourceMilestone(item.sourceMilestoneId(), sourceById);
				int maxSubs = item.maxSubmissions() != null ? item.maxSubmissions() : defaultMaxSubmissions;
				result.add(new AssignmentMilestone(assignment, linkedSource, item.title().trim(),
						trimToNull(item.deliverableDescription()), item.orderIndex(), item.dueAt(), maxSubs));
			}
			return result;
		}

		if (sourceMilestones.isEmpty()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Yêu cầu dự án chưa có mốc mẫu; vui lòng cấu hình ít nhất 1 mốc cho lớp học phần");
		}

		List<AssignmentMilestone> cloned = new ArrayList<>(sourceMilestones.size());
		for (Milestone source : sourceMilestones) {
			Instant dueAt = resolveDefaultDueAt(source, requirement, now);
			cloned.add(new AssignmentMilestone(assignment, source, source.getTitle(),
					source.getDeliverableDescription(), source.getOrderIndex(), dueAt, defaultMaxSubmissions));
		}
		return cloned;
	}

	private List<AssignmentMilestone> syncClassMilestones(Assignment assignment, List<AssignmentMilestone> existing,
			List<AssignmentMilestoneItemRequest> sortedInputs, Map<Long, Milestone> sourceById,
			int defaultMaxSubmissions) {
		List<AssignmentMilestone> retained = new ArrayList<>(sortedInputs.size());
		for (int i = 0; i < sortedInputs.size(); i++) {
			AssignmentMilestoneItemRequest item = sortedInputs.get(i);
			int maxSubs = item.maxSubmissions() != null ? item.maxSubmissions() : defaultMaxSubmissions;
			if (i < existing.size()) {
				AssignmentMilestone current = existing.get(i);
				current.updateDetails(item.title().trim(), trimToNull(item.deliverableDescription()), item.orderIndex(),
						item.dueAt(), maxSubs);
				retained.add(current);
			} else {
				Milestone linkedSource = resolveSourceMilestone(item.sourceMilestoneId(), sourceById);
				retained.add(new AssignmentMilestone(assignment, linkedSource, item.title().trim(),
						trimToNull(item.deliverableDescription()), item.orderIndex(), item.dueAt(), maxSubs));
			}
		}

		if (existing.size() > sortedInputs.size()) {
			assignmentMilestoneRepository.deleteAll(existing.subList(sortedInputs.size(), existing.size()));
		}

		return assignmentMilestoneRepository.saveAll(retained);
	}

	private List<AssignmentMilestoneItemRequest> validateAndSortMilestoneItems(
			List<AssignmentMilestoneItemRequest> items) {
		if (items == null || items.isEmpty()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Bài tập lớp học phần phải có ít nhất 1 mốc thực hiện");
		}
		Set<Integer> seenOrders = new HashSet<>();
		for (AssignmentMilestoneItemRequest item : items) {
			if (!seenOrders.add(item.orderIndex())) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Thứ tự mốc bài tập (orderIndex = " + item.orderIndex() + ") bị trùng lặp");
			}
		}
		return items.stream().sorted(Comparator.comparingInt(AssignmentMilestoneItemRequest::orderIndex)).toList();
	}

	private Map<Long, Milestone> indexSourceMilestones(Long requirementId) {
		Map<Long, Milestone> byId = new HashMap<>();
		for (Milestone m : milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(requirementId)) {
			byId.put(m.getId(), m);
		}
		return byId;
	}

	private Milestone resolveSourceMilestone(Long sourceMilestoneId, Map<Long, Milestone> sourceById) {
		if (sourceMilestoneId == null) {
			return null;
		}
		Milestone linked = sourceById.get(sourceMilestoneId);
		if (linked == null) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Mốc gốc (sourceMilestoneId = " + sourceMilestoneId + ") không thuộc yêu cầu dự án này");
		}
		return linked;
	}

	private Instant resolveDefaultDueAt(Milestone source, Requirement requirement, Instant now) {
		if (source.getDueOffsetDays() > 0) {
			return now.plus(Duration.ofDays(source.getDueOffsetDays()));
		}
		if (requirement.getOverallDeadline() != null) {
			return requirement.getOverallDeadline();
		}
		return now.plus(Duration.ofDays(DEFAULT_MILESTONE_STEP_DAYS * Math.max(1, source.getOrderIndex())));
	}

	private void notifyClassStudents(CourseClass courseClass, Assignment assignment, String title, String content) {
		Set<Student> students = courseClass.getStudents();
		if (students == null || students.isEmpty()) {
			return;
		}
		List<NotificationCommand> commands = students.stream().map(student -> {
			User user = student.getUser();
			return new NotificationCommand(user.getId(), user.getEmail(), NotificationEventType.TASK_ASSIGNED,
					NotificationChannel.BOTH, title, content, "ASSIGNMENT", assignment.getId());
		}).toList();
		notificationService.sendBatch(commands);
	}

	private AssignmentResponse toAssignmentResponse(Assignment assignment) {
		List<AssignmentMilestone> milestones = assignmentMilestoneRepository
				.findByAssignmentIdOrderByOrderIndexAsc(assignment.getId());
		boolean hasSubmissions = submissionRepository.existsByAssignmentMilestoneAssignmentId(assignment.getId());
		return AssignmentResponse.from(assignment, milestones, hasSubmissions);
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
