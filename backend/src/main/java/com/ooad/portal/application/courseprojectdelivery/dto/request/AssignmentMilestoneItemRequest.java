package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Class-specific milestone customization item used when assigning or updating a
 * project task for a course class (UC13, P1-06).
 *
 * @author @Sonsiunhan
 */
public record AssignmentMilestoneItemRequest(Long sourceMilestoneId,
		@NotBlank(message = "Tiêu đề mốc bài tập không được để trống") @Size(max = 255, message = "Tiêu đề mốc tối đa 255 ký tự") String title,
		String deliverableDescription, @Min(value = 1, message = "Thứ tự mốc phải lớn hơn hoặc bằng 1") int orderIndex,
		@NotNull(message = "Hạn nộp mốc không được để trống") Instant dueAt,
		@Min(value = 1, message = "Số lượt nộp tối đa mỗi mốc phải lớn hơn hoặc bằng 1") Integer maxSubmissions) {
}
