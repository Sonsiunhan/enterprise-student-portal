package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for soft-deleting a violating comment during moderation
 * (UC15).
 *
 * @author @Sonsiunhan
 */
public record ModerateCommentRequest(
		@NotBlank(message = "Lý do kiểm duyệt không được để trống") @Size(max = 500, message = "Lý do kiểm duyệt tối đa 500 ký tự") String reason) {
}
