package com.ooad.portal.application.requirementcatalog.internal;

import com.ooad.portal.application.requirementcatalog.IRequirementQuery;
import com.ooad.portal.application.requirementcatalog.dto.response.PublicRequirementDetailResponse;
import com.ooad.portal.application.requirementcatalog.dto.response.PublicRequirementSummaryResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.requirementmanagement.Milestone;
import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import com.ooad.portal.persistence.repository.requirementmanagement.MilestoneRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementReceptionRepository;
import com.ooad.portal.persistence.repository.requirementmanagement.RequirementRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Package-private internal service handling public requirement search and
 * detail inspection for lecturers (UC11). External callers MUST go through
 * {@link IRequirementQuery}.
 *
 * @author Hieu
 */
@Service
class RequirementQueryService {

	private final RequirementRepository requirementRepository;
	private final MilestoneRepository milestoneRepository;
	private final RequirementReceptionRepository receptionRepository;

	RequirementQueryService(RequirementRepository requirementRepository, MilestoneRepository milestoneRepository,
			RequirementReceptionRepository receptionRepository) {
		this.requirementRepository = requirementRepository;
		this.milestoneRepository = milestoneRepository;
		this.receptionRepository = receptionRepository;
	}

	@Transactional(readOnly = true)
	PageResponse<PublicRequirementSummaryResponse> searchPublishedRequirements(String keyword, String domainTag,
			Long enterpriseId, String enterpriseName, boolean openOnly, Long currentUserId, Pageable pageable) {
		Instant now = Instant.now();
		Instant minDeadline = openOnly ? now : null;
		Set<Long> receivedIds = loadReceivedRequirementIds(currentUserId);

		Page<PublicRequirementSummaryResponse> page = requirementRepository
				.searchPublicRequirements(RequirementStatus.PUBLISHED, trimToNull(keyword), trimToNull(domainTag),
						enterpriseId, trimToNull(enterpriseName), minDeadline, pageable)
				.map(req -> PublicRequirementSummaryResponse.from(req, now, receivedIds.contains(req.getId())));
		return PageResponse.from(page);
	}

	@Transactional(readOnly = true)
	PublicRequirementDetailResponse getRequirementDetails(Long requirementId, Long currentUserId) {
		Requirement requirement = requirementRepository.findWithEnterpriseById(requirementId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu dự án"));

		boolean receivedByCaller = currentUserId != null
				&& receptionRepository.existsByRequirementIdAndLecturerUserId(requirementId, currentUserId);

		if (requirement.getStatus() != RequirementStatus.PUBLISHED && !receivedByCaller) {
			throw new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy yêu cầu dự án công khai");
		}

		List<Milestone> milestones = milestoneRepository.findByRequirementIdOrderByOrderIndexAsc(requirementId);
		return PublicRequirementDetailResponse.from(requirement, milestones, Instant.now(), receivedByCaller);
	}

	private Set<Long> loadReceivedRequirementIds(Long currentUserId) {
		if (currentUserId == null) {
			return Set.of();
		}
		return receptionRepository.findByLecturerUserId(currentUserId).stream()
				.map(RequirementReception::getRequirement).map(Requirement::getId).collect(Collectors.toSet());
	}

	private String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
