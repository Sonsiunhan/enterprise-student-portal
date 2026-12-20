package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for inviting a classmate into an active student group (UC16).
 *
 * @author @Sonsiunhan
 */
public record InviteMemberRequest(@NotNull(message = "Mã sinh viên được mời không được để trống") Long invitedStudentId,
		@Min(value = 1, message = "Thời hạn lời mời tối thiểu 1 giờ") @Max(value = 168, message = "Thời hạn lời mời tối đa 168 giờ (7 ngày)") Integer expiresInHours) {
}
