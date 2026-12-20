package com.ooad.portal.application.requirementcatalog.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Template milestone item defined inside an enterprise requirement payload
 * (UC09).
 *
 * @author Hieu
 */
public record MilestoneItemRequest(
		@NotBlank(message = "Tên mốc dự án không được để trống") @Size(max = 255, message = "Tên mốc dự án không được vượt quá 255 ký tự") String title,
		@Size(max = 5000, message = "Mô tả sản phẩm bàn giao không được vượt quá 5000 ký tự") String deliverableDescription,
		@NotNull(message = "Thứ tự mốc không được để trống") @Min(value = 1, message = "Thứ tự mốc phải lớn hơn hoặc bằng 1") Integer orderIndex,
		@NotNull(message = "Thời hạn dự kiến (số ngày) không được để trống") @Min(value = 1, message = "Thời hạn dự kiến phải lớn hơn hoặc bằng 1 ngày") Integer dueOffsetDays) {
}
