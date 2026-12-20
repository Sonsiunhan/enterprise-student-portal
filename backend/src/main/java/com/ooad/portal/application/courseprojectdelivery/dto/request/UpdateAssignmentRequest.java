package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request payload for updating an active class assignment and optionally its
 * class-specific milestones (UC13).
 *
 * @author @Sonsiunhan
 */
public record UpdateAssignmentRequest(
		@NotBlank(message = "Tiêu đề bài tập không được để trống") @Size(max = 255, message = "Tiêu đề bài tập tối đa 255 ký tự") String title,
		String instructions,
		@Min(value = 1, message = "Số thành viên tối thiểu của nhóm phải lớn hơn hoặc bằng 1") int minGroupSize,
		@Min(value = 1, message = "Số thành viên tối đa của nhóm phải lớn hơn hoặc bằng 1") int maxGroupSize,
		@Min(value = 1, message = "Số lượt nộp tối đa mỗi mốc phải lớn hơn hoặc bằng 1") int maxSubmissionsPerMilestone,
		@Valid List<AssignmentMilestoneItemRequest> milestones) {
}
