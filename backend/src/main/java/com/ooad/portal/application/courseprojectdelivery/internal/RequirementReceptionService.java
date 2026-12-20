package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.RequirementReceptionResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.accountmanagement.LecturerRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling lecturer requirement adoption and
 * cancellation rules (UC12, P1-05). External callers MUST go through
 * {@link ICourseDelivery}.
 *
 * @author Hieu
 */
@Service
class RequirementReceptionService {

	private final RequirementRepository requirementRepository;
	private final RequirementReceptionRepository receptionRepository;
	private final LecturerRepository lecturerRepository;
	private final AssignmentRepository assignmentRepository;

	RequirementReceptionService(RequirementRepository requirementRepository,
			RequirementReceptionRepository receptionRepository, LecturerRepository lecturerRepository,
			AssignmentRepository assignmentRepository) {
		this.requirementRepository = requirementRepository;
		this.receptionRepository = receptionRepository;
		this.lecturerRepository = lecturerRepository;
		this.assignmentRepository = assignmentRepository;
	}

	/**
	 * Records a lecturer adopting a published requirement within the same
	 * transaction that validates status, registration deadline, and per-lecturer
	 * uniqueness while allowing multiple distinct lecturers to adopt the same
	 * requirement (UC12, P1-05).
	 *
	 * @author Hieu
	 */
	@Transactional
	RequirementReceptionResponse receiveRequirement(Long requirementId, Long lecturerUserId,
			ReceiveRequirementRequest request) {
		Lecturer lecturer = lecturerRepository.findById(lecturerUserId).orElseThrow(
				() -> new BusinessException(ErrorCode.FORBIDDEN, "Tài khoản hiện tại không phải hồ sơ giảng viên"));

		Requirement requirement = requirementRepository.findByIdForUpdate(requirementId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu dự án"));

		if (requirement.getStatus() != RequirementStatus.PUBLISHED) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Chỉ có thể tiếp nhận yêu cầu đang ở trạng thái công khai mở đăng ký");
		}

		Instant now = Instant.now();
		if (requirement.getRegistrationDeadline() != null && requirement.getRegistrationDeadline().isBefore(now)) {
			throw new BusinessException(ErrorCode.CONFLICT, "Yêu cầu dự án đã quá thời hạn mở đăng ký tiếp nhận");
		}

		if (receptionRepository.existsByRequirementIdAndLecturerUserId(requirementId, lecturerUserId)) {
			throw new BusinessException(ErrorCode.CONFLICT, "Bạn đã tiếp nhận yêu cầu dự án này trước đó");
		}

		String cleanNotes = request != null ? trimToNull(request.notes()) : null;
		RequirementReception saved = receptionRepository
				.save(new RequirementReception(requirement, lecturer, now, cleanNotes));
		return RequirementReceptionResponse.from(saved, false);
	}

	@Transactional
	void cancelReception(Long requirementId, Long lecturerUserId) {
		RequirementReception reception = receptionRepository
				.findByRequirementIdAndLecturerUserId(requirementId, lecturerUserId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Bạn chưa tiếp nhận yêu cầu dự án này"));

		if (assignmentRepository.existsByReceptionId(reception.getId())) {
			throw new BusinessException(ErrorCode.CONFLICT,
					"Không thể hủy tiếp nhận vì yêu cầu đã được giao thành bài tập cho lớp học phần");
		}

		receptionRepository.delete(reception);
	}

	@Transactional(readOnly = true)
	List<RequirementReceptionResponse> listReceivedRequirements(Long lecturerUserId) {
		return receptionRepository.findWithRequirementByLecturerUserIdOrderByReceivedAtDesc(lecturerUserId).stream()
				.map(reception -> RequirementReceptionResponse.from(reception,
						assignmentRepository.existsByReceptionId(reception.getId())))
				.toList();
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
