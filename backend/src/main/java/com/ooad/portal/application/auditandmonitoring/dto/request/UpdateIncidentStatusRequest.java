package com.ooad.portal.application.auditandmonitoring.dto.request;

import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating the resolution status of an incident record
 * (UC07).
 *
 * @author @Sonsiunhan
 */
public record UpdateIncidentStatusRequest(
		@NotNull(message = "Trạng thái sự cố không được để trống") IncidentStatus status,
		@Size(max = 2000, message = "Ghi chú xử lý tối đa 2000 ký tự") String resolutionNote) {
}
