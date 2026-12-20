package com.ooad.portal.application.accountmanagement.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Administrative request payload for updating basic user details or assigned
 * role (UC05).
 *
 * @author Hieu
 */
public record AdminUpdateAccountRequest(
		@NotBlank(message = "Họ và tên không được để trống") @Size(max = 150, message = "Họ và tên không được vượt quá 150 ký tự") String fullName,
		@Size(max = 30, message = "Số điện thoại không được vượt quá 30 ký tự") @Pattern(regexp = "^\\s*$|^[0-9+()\\-\\s]{8,20}$", message = "Số điện thoại không đúng định dạng") String phone,
		@Size(max = 50, message = "Mã vai trò không được vượt quá 50 ký tự") String role) {
}
