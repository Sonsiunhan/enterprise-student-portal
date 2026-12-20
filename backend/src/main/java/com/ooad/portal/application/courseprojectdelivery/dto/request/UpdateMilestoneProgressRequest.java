package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating a student group's completion percentage and note
 * on an assignment milestone (UC17).
 *
 * @author @Sonsiunhan
 */
public record UpdateMilestoneProgressRequest(
		@Min(value = 0, message = "Tiến độ phải nằm trong khoảng 0 đến 100") @Max(value = 100, message = "Tiến độ phải nằm trong khoảng 0 đến 100") int progressPercent,
		@Size(max = 2000, message = "Ghi chú tiến độ tối đa 2000 ký tự") String note) {
}
