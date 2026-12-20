package com.ooad.portal.application.auditandmonitoring.internal;

import com.ooad.portal.application.auditandmonitoring.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.CreateIncidentRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.UpdateIncidentStatusRequest;
import com.ooad.portal.application.auditandmonitoring.dto.response.AuditLogResponse;
import com.ooad.portal.application.auditandmonitoring.dto.response.IncidentRecordResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.systemmonitoring.AuditLog;
import com.ooad.portal.domain.systemmonitoring.IncidentRecord;
import com.ooad.portal.domain.systemmonitoring.IncidentSeverity;
import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.IncidentRecordRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Internal application service handling audit log filtering and
 * {@link IncidentRecord} lifecycle management (UC07).
 *
 * @author @Sonsiunhan
 */
@Service
class SystemMonitoringService {

	private final AuditLogRepository auditLogRepository;
	private final IncidentRecordRepository incidentRecordRepository;
	private final UserRepository userRepository;

	SystemMonitoringService(AuditLogRepository auditLogRepository, IncidentRecordRepository incidentRecordRepository,
			UserRepository userRepository) {
		this.auditLogRepository = auditLogRepository;
		this.incidentRecordRepository = incidentRecordRepository;
		this.userRepository = userRepository;
	}

	/**
	 * Queries immutable audit logs with optional time-range, actor, action, status,
	 * and keyword filters.
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional(readOnly = true)
	PageResponse<AuditLogResponse> queryAuditLogs(AuditLogFilterRequest filter, Pageable pageable) {
		validateTimeRange(filter);
		Pageable effectivePageable = pageable.getSort().isSorted()
				? pageable
				: PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
						Sort.by(Sort.Direction.DESC, "timestamp"));
		Page<AuditLogResponse> page = auditLogRepository.findAll(buildAuditLogSpecification(filter), effectivePageable)
				.map(this::toAuditLogResponse);
		return PageResponse.from(page);
	}

	/**
	 * Lists incidents optionally filtered by status and severity.
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional(readOnly = true)
	PageResponse<IncidentRecordResponse> listIncidents(IncidentStatus status, IncidentSeverity severity,
			Pageable pageable) {
		Pageable effectivePageable = pageable.getSort().isSorted()
				? pageable
				: PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
						Sort.by(Sort.Direction.DESC, "createdAt"));
		Specification<IncidentRecord> spec = (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (status != null) {
				predicates.add(cb.equal(root.get("status"), status));
			}
			if (severity != null) {
				predicates.add(cb.equal(root.get("severity"), severity));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
		Page<IncidentRecordResponse> page = incidentRecordRepository.findAll(spec, effectivePageable)
				.map(this::toIncidentResponse);
		return PageResponse.from(page);
	}

	/**
	 * Creates a new {@link IncidentRecord} in {@code OPEN} status, verifying
	 * optional links to {@link AuditLog} and assignee {@link User}.
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	IncidentRecordResponse createIncident(CreateIncidentRequest request) {
		AuditLog linkedAuditLog = null;
		if (request.auditLogId() != null) {
			linkedAuditLog = auditLogRepository.findById(request.auditLogId()).orElseThrow(
					() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bản ghi nhật ký liên kết"));
		}
		User assignee = null;
		if (request.assignedToUserId() != null) {
			assignee = userRepository.findById(request.assignedToUserId()).orElseThrow(
					() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy người được phân công xử lý"));
		}

		IncidentRecord incident = new IncidentRecord(request.title().trim(), request.description().trim(),
				request.severity(), linkedAuditLog, assignee);
		IncidentRecord saved = incidentRecordRepository.save(incident);
		return toIncidentResponse(saved);
	}

	/**
	 * Updates an incident's status and resolution note, stamping {@code resolvedAt}
	 * automatically when transitioning to {@code RESOLVED} or {@code CLOSED}.
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	IncidentRecordResponse updateIncidentStatus(Long incidentId, UpdateIncidentStatusRequest request) {
		IncidentRecord incident = incidentRecordRepository.findById(incidentId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy sự cố yêu cầu"));
		String trimmedNote = request.resolutionNote() != null ? request.resolutionNote().trim() : null;
		incident.updateStatus(request.status(), trimmedNote, Instant.now());
		IncidentRecord saved = incidentRecordRepository.save(incident);
		return toIncidentResponse(saved);
	}

	Specification<AuditLog> buildAuditLogSpecification(AuditLogFilterRequest filter) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (filter == null) {
				return cb.conjunction();
			}
			if (filter.from() != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.get("timestamp"), filter.from()));
			}
			if (filter.to() != null) {
				predicates.add(cb.lessThanOrEqualTo(root.get("timestamp"), filter.to()));
			}
			if (filter.actorId() != null) {
				predicates.add(cb.equal(root.get("actor").get("id"), filter.actorId()));
			}
			if (filter.action() != null && !filter.action().isBlank()) {
				predicates.add(cb.equal(cb.upper(root.get("action")), filter.action().trim().toUpperCase(Locale.ROOT)));
			}
			if (filter.businessResult() != null && !filter.businessResult().isBlank()) {
				predicates.add(cb.equal(cb.upper(root.get("businessResult")),
						filter.businessResult().trim().toUpperCase(Locale.ROOT)));
			}
			if (filter.responseStatus() != null) {
				predicates.add(cb.equal(root.get("responseStatus"), filter.responseStatus()));
			}
			if (filter.keyword() != null && !filter.keyword().isBlank()) {
				String pattern = "%" + filter.keyword().trim().toLowerCase(Locale.ROOT) + "%";
				predicates.add(cb.or(cb.like(cb.lower(cb.coalesce(root.get("action"), "")), pattern),
						cb.like(cb.lower(cb.coalesce(root.get("resourceType"), "")), pattern),
						cb.like(cb.lower(cb.coalesce(root.get("resourceId"), "")), pattern),
						cb.like(cb.lower(cb.coalesce(root.get("sourceIp"), "")), pattern),
						cb.like(cb.lower(cb.coalesce(root.get("details"), "")), pattern)));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
	}

	void validateTimeRange(AuditLogFilterRequest filter) {
		if (filter != null && filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Thời điểm bắt đầu (from) không được lớn hơn thời điểm kết thúc (to)");
		}
	}

	private AuditLogResponse toAuditLogResponse(AuditLog log) {
		User actor = log.getActor();
		return new AuditLogResponse(log.getId(), log.getTimestamp(), actor != null ? actor.getId() : null,
				actor != null ? actor.getEmail() : null, actor != null ? actor.getFullName() : null, log.getAction(),
				log.getResourceType(), log.getResourceId(), log.getSourceIp(), log.getResponseStatus(),
				log.getBusinessResult(), log.getDetails());
	}

	private IncidentRecordResponse toIncidentResponse(IncidentRecord incident) {
		AuditLog auditLog = incident.getAuditLog();
		User assignedTo = incident.getAssignedTo();
		return new IncidentRecordResponse(incident.getId(), incident.getTitle(), incident.getDescription(),
				incident.getSeverity(), incident.getStatus(), auditLog != null ? auditLog.getId() : null,
				assignedTo != null ? assignedTo.getId() : null, assignedTo != null ? assignedTo.getEmail() : null,
				incident.getResolutionNote(), incident.getResolvedAt(), incident.getCreatedAt(),
				incident.getUpdatedAt());
	}
}
