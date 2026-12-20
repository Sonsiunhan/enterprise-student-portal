package com.ooad.portal.application.auditandmonitoring.dto.request;

import com.ooad.portal.domain.systemmonitoring.IncidentSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for logging a new operational or security incident (UC07).
 *
 * @author @Sonsiunhan
 */
public record CreateIncidentRequest(
		@NotBlank(message = "Tiêu đề sự cố không được để trống") @Size(max = 255, message = "Tiêu đề sự cố tối đa 255 ký tự") String title,
		@NotBlank(message = "Mô tả sự cố không được để trống") String description,
		@NotNull(message = "Mức độ nghiêm trọng không được để trống") IncidentSeverity severity, Long auditLogId,
		Long assignedToUserId) {
}
