package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for posting a discussion comment via REST or STOMP WebSocket
 * (UC15).
 *
 * @author @Sonsiunhan
 */
public record PostCommentRequest(
		@NotBlank(message = "Nội dung bình luận không được để trống") @Size(max = 4000, message = "Nội dung bình luận tối đa 4000 ký tự") String content) {
}
