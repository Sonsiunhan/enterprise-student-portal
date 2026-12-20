package com.ooad.portal.application.accountmanagement.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for changing the authenticated user's password after
 * verifying the current password (UC03).
 *
 * @author Hieu
 */
public record ChangePasswordRequest(@NotBlank(message = "Mật khẩu hiện tại không được để trống") String currentPassword,
		@NotBlank(message = "Mật khẩu mới không được để trống") @Size(min = 8, max = 100, message = "Mật khẩu mới phải từ 8 đến 100 ký tự") String newPassword,
		String confirmPassword) {
}
