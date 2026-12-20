package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request payload for assigning an adopted enterprise requirement to a course
 * class (UC13). When {@code milestones} is omitted or empty, source template
 * milestones from the requirement are automatically cloned.
 *
 * @author @Sonsiunhan
 */
public record AssignTaskRequest(@NotNull(message = "Mã lớp học phần không được để trống") Long courseClassId,
		@NotNull(message = "Mã tiếp nhận yêu cầu không được để trống") Long receptionId,
		@NotBlank(message = "Tiêu đề bài tập không được để trống") @Size(max = 255, message = "Tiêu đề bài tập tối đa 255 ký tự") String title,
		String instructions,
		@Min(value = 1, message = "Số thành viên tối thiểu của nhóm phải lớn hơn hoặc bằng 1") int minGroupSize,
		@Min(value = 1, message = "Số thành viên tối đa của nhóm phải lớn hơn hoặc bằng 1") int maxGroupSize,
		@Min(value = 1, message = "Số lượt nộp tối đa mỗi mốc phải lớn hơn hoặc bằng 1") int maxSubmissionsPerMilestone,
		@Valid List<AssignmentMilestoneItemRequest> milestones) {
}
