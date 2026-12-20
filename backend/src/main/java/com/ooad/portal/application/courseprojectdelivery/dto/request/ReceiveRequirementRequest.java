package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.Size;

/**
 * Optional request body submitted when a lecturer adopts a published
 * requirement (UC12).
 *
 * @author Hieu
 */
public record ReceiveRequirementRequest(
		@Size(max = 2000, message = "Ghi chú tiếp nhận không được vượt quá 2000 ký tự") String notes) {
}
