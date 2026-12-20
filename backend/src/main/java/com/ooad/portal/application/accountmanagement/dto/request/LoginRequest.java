package com.ooad.portal.application.accountmanagement.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Immutable credentials payload for {@code POST /api/v1/auth/login} (UC01).
 *
 * @author @Sonsiunhan
 */
public record LoginRequest(
		@NotBlank(message = "Email không được để trống") @Email(message = "Email không đúng định dạng") String email,
		@NotBlank(message = "Mật khẩu không được để trống") String password) {
}
