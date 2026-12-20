package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for creating a student project group within an assignment
 * (UC16).
 *
 * @author @Sonsiunhan
 */
public record CreateGroupRequest(@NotNull(message = "Mã bài tập không được để trống") Long assignmentId,
		@NotBlank(message = "Tên nhóm không được để trống") @Size(max = 150, message = "Tên nhóm tối đa 150 ký tự") String name) {
}
