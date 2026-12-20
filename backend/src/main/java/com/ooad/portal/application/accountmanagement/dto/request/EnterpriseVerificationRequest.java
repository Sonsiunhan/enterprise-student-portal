package com.ooad.portal.application.accountmanagement.dto.request;

import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Administrative decision payload for verifying an enterprise registration
 * profile (UC04).
 *
 * @author @Sonsiunhan
 */
public record EnterpriseVerificationRequest(
		@NotNull(message = "Vui lòng chọn quyết định xác minh") EnterpriseVerificationStatus decision,
		@Size(max = 2000, message = "Ghi chú không vượt quá 2000 ký tự") String note) {
}
