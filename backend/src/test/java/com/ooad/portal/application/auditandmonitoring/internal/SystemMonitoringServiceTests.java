package com.ooad.portal.application.auditandmonitoring.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.auditandmonitoring.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.CreateIncidentRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.UpdateIncidentStatusRequest;
import com.ooad.portal.application.auditandmonitoring.dto.response.IncidentRecordResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.systemmonitoring.IncidentRecord;
import com.ooad.portal.domain.systemmonitoring.IncidentSeverity;
import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.IncidentRecordRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

/**
 * Unit tests for {@link SystemMonitoringService} (SON-14, UC07).
 *
 * @author @Sonsiunhan
 */
class SystemMonitoringServiceTests {

	private AuditLogRepository auditLogRepository;
	private IncidentRecordRepository incidentRecordRepository;
	private UserRepository userRepository;
	private SystemMonitoringService service;

	@BeforeEach
	void setUp() {
		auditLogRepository = mock(AuditLogRepository.class);
		incidentRecordRepository = mock(IncidentRecordRepository.class);
		userRepository = mock(UserRepository.class);
		service = new SystemMonitoringService(auditLogRepository, incidentRecordRepository, userRepository);
	}

	@Test
	void queryAuditLogsRejectsInvalidTimeRange() {
		Instant now = Instant.now();
		AuditLogFilterRequest invalidFilter = AuditLogFilterRequest.between(now, now.minusSeconds(60));

		assertThatThrownBy(() -> service.queryAuditLogs(invalidFilter, PageRequest.of(0, 20)))
				.isInstanceOf(BusinessException.class).extracting("errorCode").isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void createIncidentFailsWhenAuditLogNotFound() {
		when(auditLogRepository.findById(999L)).thenReturn(Optional.empty());
		CreateIncidentRequest request = new CreateIncidentRequest("Brute force alert", "Repeated failed logins",
				IncidentSeverity.HIGH, 999L, null);

		assertThatThrownBy(() -> service.createIncident(request)).isInstanceOf(BusinessException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
	}

	@Test
	void createAndResolveIncidentStampsResolvedAt() {
		IncidentRecord created = new IncidentRecord("MinIO timeout", "Storage latency spike", IncidentSeverity.MEDIUM,
				null, null);
		when(incidentRecordRepository.save(any(IncidentRecord.class))).thenAnswer(inv -> inv.getArgument(0));
		when(incidentRecordRepository.findById(10L)).thenReturn(Optional.of(created));

		IncidentRecordResponse createdRes = service.createIncident(new CreateIncidentRequest("MinIO timeout",
				"Storage latency spike", IncidentSeverity.MEDIUM, null, null));
		assertThat(createdRes.status()).isEqualTo(IncidentStatus.OPEN);
		assertThat(createdRes.resolvedAt()).isNull();

		IncidentRecordResponse resolvedRes = service.updateIncidentStatus(10L,
				new UpdateIncidentStatusRequest(IncidentStatus.RESOLVED, "Restarted MinIO node"));
		assertThat(resolvedRes.status()).isEqualTo(IncidentStatus.RESOLVED);
		assertThat(resolvedRes.resolutionNote()).isEqualTo("Restarted MinIO node");
		assertThat(resolvedRes.resolvedAt()).isNotNull();
	}
}
