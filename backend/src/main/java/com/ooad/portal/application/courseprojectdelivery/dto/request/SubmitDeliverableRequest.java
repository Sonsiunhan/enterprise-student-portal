package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for submitting a versioned deliverable file (already
 * confirmed on MinIO via {@code /api/v1/files/confirm-upload}) for a milestone
 * (UC17).
 *
 * @author @Sonsiunhan
 */
public record SubmitDeliverableRequest(@NotNull(message = "Mã tệp sản phẩm nộp không được để trống") Long fileId,
		@Size(max = 2000, message = "Ghi chú bài nộp tối đa 2000 ký tự") String note,
		@Size(max = 100, message = "Khóa chống trùng (idempotencyKey) tối đa 100 ký tự") String idempotencyKey) {
}
