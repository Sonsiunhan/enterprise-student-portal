package com.ooad.portal.application.requirementcatalog.internal;

import com.ooad.portal.application.requirementcatalog.IRequirementCatalog;
import com.ooad.portal.application.requirementcatalog.dto.request.CreateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.MilestoneItemRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.UpdateRequirementRequest;
import com.ooad.portal.application.requirementcatalog.dto.request.UpdateRequirementStatusRequest;
import com.ooad.portal.application.requirementcatalog.dto.response.EnterpriseRequirementResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling enterprise requirement CRUD,
 * template milestone synchronization, {@code DRAFT -> PUBLISHED -> CLOSED}
 * lifecycle rules, deletion guards, and Kafka notifications to receiving
 * lecturers (UC09). External callers MUST go through
 * {@link IRequirementCatalog}.
 *
 * @author Hieu
 */
@Service
class EnterpriseRequirementService {

	private final RequirementRepository requirementRepository;
	private final MilestoneRepository milestoneRepository;
	private final RequirementReceptionRepository receptionRepository;
	private final EnterpriseRepository enterpriseRepository;
	private final INotificationService notificationService;

	EnterpriseRequirementService(RequirementRepository requirementRepository, MilestoneRepository milestoneRepository,
			RequirementReceptionRepository receptionRepository, EnterpriseRepository enterpriseRepository,
			INotificationService notificationService) {
		this.requirementRepository = requirementRepository;
		this.milestoneRepository = milestoneRepository;
		this.receptionRepository = receptionRepository;
		this.enterpriseRepository = enterpriseRepository;
		this.notificationService = notificationService;
	}

	@Transactional
	EnterpriseRequirementResponse createRequirement(Long enterpriseUserId, CreateRequirementRequest request) {
		Enterprise enterprise = loadVerifiedEnterprise(enterpriseUserId);
		RequirementStatus initialStatus = request.status() != null ? request.status() : RequirementStatus.DRAFT;
		if (initialStatus == RequirementStatus.CLOSED) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Không thể tạo mới yêu cầu ở trạng thái Đã đóng");
		}
		validateDeadlines(request.registrationDeadline(), request.overallDeadline());
		List<MilestoneItemRequest> sortedInputs = validateAndSortMilestones(request.milestones());

		Requirement requirement = new Requirement(enterprise, request.title().trim(), trimToNull(request.objective()),
				request.description().trim(), trimToNull(request.domainTag()), trimToNull(request.techStack()),
				initialStatus, request.registrationDeadline(), request.overallDeadline());
		Requirement savedRequirement = requirementRepository.save(requirement);

		List<Milestone> milestones = sortedInputs.stream()
				.map(item -> new Milestone(savedRequirement, item.title().trim(),
						trimToNull(item.deliverableDescription()), item.orderIndex(), item.dueOffsetDays()))
				.toList();
		List<Milestone> savedMilestones = milestoneRepository.saveAll(milestones);

		return EnterpriseRequirementResponse.from(savedRequirement, savedMilestones, 0L);
	}

	@Transactional(readOnly = true)
	PageResponse<EnterpriseRequirementResponse> listEnterpriseRequirements(Long enterpriseUserId,
			RequirementStatus status, String keyword, Pageable pageable) {
		Page<EnterpriseRequirementResponse> page = requirementRepository
				.searchEnterpriseRequirements(enterpriseUserId, status, trimToNull(keyword), pageable)
				.map(this::toDetailResponse);
		return PageResponse.from(page);
	}

	@Transactional(readOnly = true)
	EnterpriseRequirementResponse getEnterpriseRequirement(Long enterpriseUserId, Long requirementId) {
		Requirement requirement = loadOwnedRequirement(enterpriseUserId, requirementId);
		return toDetailResponse(requirement);
	}

	@Transactional
	EnterpriseRequirementResponse updateRequirement(Long enterpriseUserId, Long requirementId,
			UpdateRequirementRequest request) {
		Requirement requirement = loadOwnedRequirement(enterpriseUserId, requirementId);
		if (requirement.getStatus() == RequirementStatus.CLOSED) {
			throw new BusinessException(ErrorCode.CONFLICT, "Không thể chỉnh sửa nội dung yêu cầu đã đóng");
		}
		validateDeadlines(request.registrationDeadline(), request.overallDeadline());

		requirement.updateContent(request.title().trim(), trimToNull(request.objective()), request.description().trim(),
				trimToNull(request.domainTag()), trimToNull(request.techStack()), request.registrationDeadline(),
				request.overallDeadline());
		Requirement savedRequirement = requirementRepository.save(requirement);

		List<Milestone> milestones;
		if (request.milestones() != null) {
			List<MilestoneItemRequest> sortedInputs = validateAndSortMilestones(request.milestones());
			milestones = syncMilestones(savedRequirement, sortedInputs);
		} else {
			milestones = milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(requirementId);
		}

		List<RequirementReception> receptions = receptionRepository.findWithLecturerByRequirementId(requirementId);
		if (!receptions.isEmpty()) {
			notifyReceivingLecturers(savedRequirement, receptions,
					"Yêu cầu dự án đã được doanh nghiệp cập nhật: " + savedRequirement.getTitle(),
					"Doanh nghiệp " + savedRequirement.getEnterprise().getCompanyName()
							+ " vừa cập nhật nội dung/mốc dự án gốc của yêu cầu \"" + savedRequirement.getTitle()
							+ "\". Vui lòng kiểm tra để chủ động điều chỉnh trên lớp học phần nếu cần.");
		}

		return EnterpriseRequirementResponse.from(savedRequirement, milestones, receptions.size());
	}

	@Transactional
	EnterpriseRequirementResponse changeRequirementStatus(Long enterpriseUserId, Long requirementId,
			UpdateRequirementStatusRequest request) {
		Requirement requirement = loadOwnedRequirement(enterpriseUserId, requirementId);
		RequirementStatus currentStatus = requirement.getStatus();
		RequirementStatus targetStatus = request.status();

		if (!isValidLifecycleTransition(currentStatus, targetStatus)) {
			throw new BusinessException(ErrorCode.CONFLICT, "Chuyển đổi trạng thái không hợp lệ từ " + currentStatus
					+ " sang " + targetStatus + " (vòng đời hợp lệ: DRAFT -> PUBLISHED -> CLOSED)");
		}

		List<Milestone> milestones = milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(requirementId);
		if (targetStatus == RequirementStatus.PUBLISHED && milestones.isEmpty()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Yêu cầu dự án phải có ít nhất 1 mốc thực hiện trước khi công bố");
		}

		requirement.changeStatus(targetStatus);
		Requirement savedRequirement = requirementRepository.save(requirement);

		List<RequirementReception> receptions = receptionRepository.findWithLecturerByRequirementId(requirementId);
		if (!receptions.isEmpty()) {
			notifyReceivingLecturers(savedRequirement, receptions,
					"Trạng thái yêu cầu dự án thay đổi: " + savedRequirement.getTitle(),
					"Doanh nghiệp " + savedRequirement.getEnterprise().getCompanyName()
							+ " đã chuyển trạng thái yêu cầu \"" + savedRequirement.getTitle() + "\" sang "
							+ targetStatus + ".");
		}

		return EnterpriseRequirementResponse.from(savedRequirement, milestones, receptions.size());
	}

	@Transactional
	void deleteRequirement(Long enterpriseUserId, Long requirementId) {
		Requirement requirement = loadOwnedRequirement(enterpriseUserId, requirementId);
		if (receptionRepository.existsByRequirementId(requirementId)) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Không thể xóa yêu cầu đã có giảng viên tiếp nhận. Vui lòng chuyển sang trạng thái Đã đóng (CLOSED)");
		}
		List<Milestone> milestones = milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(requirementId);
		if (!milestones.isEmpty()) {
			milestoneRepository.deleteAll(milestones);
		}
		requirementRepository.delete(requirement);
	}

	private Enterprise loadVerifiedEnterprise(Long enterpriseUserId) {
		Enterprise enterprise = enterpriseRepository.findById(enterpriseUserId).orElseThrow(
				() -> new BusinessException(ErrorCode.FORBIDDEN, "Tài khoản hiện tại không phải hồ sơ doanh nghiệp"));
		if (enterprise.getVerificationStatus() != EnterpriseVerificationStatus.VERIFIED) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Tài khoản doanh nghiệp chưa được xác minh để đăng tải yêu cầu");
		}
		return enterprise;
	}

	private Requirement loadOwnedRequirement(Long enterpriseUserId, Long requirementId) {
		Requirement requirement = requirementRepository.findWithEnterpriseById(requirementId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu dự án"));
		if (!requirement.getEnterprise().getUserId().equals(enterpriseUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Bạn không có quyền thao tác trên yêu cầu của doanh nghiệp khác");
		}
		return requirement;
	}

	private void validateDeadlines(Instant registrationDeadline, Instant overallDeadline) {
		if (registrationDeadline != null && overallDeadline != null && registrationDeadline.isAfter(overallDeadline)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Thời hạn mở đăng ký không được muộn hơn thời hạn hoàn thành tổng thể");
		}
	}

	private List<MilestoneItemRequest> validateAndSortMilestones(List<MilestoneItemRequest> milestones) {
		if (milestones == null || milestones.isEmpty()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Yêu cầu dự án phải có ít nhất 1 mốc thực hiện");
		}
		Set<Integer> seenOrders = new HashSet<>();
		for (MilestoneItemRequest item : milestones) {
			if (!seenOrders.add(item.orderIndex())) {
				throw new BusinessException(ErrorCode.BAD_REQUEST,
						"Thứ tự mốc dự án (orderIndex = " + item.orderIndex() + ") bị trùng lặp");
			}
		}
		return milestones.stream().sorted(Comparator.comparingInt(MilestoneItemRequest::orderIndex)).toList();
	}

	private List<Milestone> syncMilestones(Requirement requirement, List<MilestoneItemRequest> sortedInputs) {
		List<Milestone> existing = milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(requirement.getId());
		List<Milestone> retained = new ArrayList<>(sortedInputs.size());

		for (int i = 0; i < sortedInputs.size(); i++) {
			MilestoneItemRequest item = sortedInputs.get(i);
			if (i < existing.size()) {
				Milestone current = existing.get(i);
				current.updateDetails(item.title().trim(), trimToNull(item.deliverableDescription()), item.orderIndex(),
						item.dueOffsetDays());
				retained.add(current);
			} else {
				retained.add(new Milestone(requirement, item.title().trim(), trimToNull(item.deliverableDescription()),
						item.orderIndex(), item.dueOffsetDays()));
			}
		}

		if (existing.size() > sortedInputs.size()) {
			milestoneRepository.deleteAll(existing.subList(sortedInputs.size(), existing.size()));
		}

		return milestoneRepository.saveAll(retained);
	}

	private boolean isValidLifecycleTransition(RequirementStatus current, RequirementStatus target) {
		if (current == RequirementStatus.DRAFT && target == RequirementStatus.PUBLISHED) {
			return true;
		}
		return current == RequirementStatus.PUBLISHED && target == RequirementStatus.CLOSED;
	}

	private void notifyReceivingLecturers(Requirement requirement, List<RequirementReception> receptions, String title,
			String content) {
		List<NotificationCommand> commands = receptions.stream().map(reception -> {
			User lecturerUser = reception.getLecturer().getUser();
			return new NotificationCommand(lecturerUser.getId(), lecturerUser.getEmail(),
					NotificationEventType.REQUIREMENT_REVIEWED, NotificationChannel.BOTH, title, content, "REQUIREMENT",
					requirement.getId());
		}).toList();
		notificationService.sendBatch(commands);
	}

	private EnterpriseRequirementResponse toDetailResponse(Requirement requirement) {
		List<Milestone> milestones = milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(requirement.getId());
		long receptionCount = receptionRepository.countByRequirementId(requirement.getId());
		return EnterpriseRequirementResponse.from(requirement, milestones, receptionCount);
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
