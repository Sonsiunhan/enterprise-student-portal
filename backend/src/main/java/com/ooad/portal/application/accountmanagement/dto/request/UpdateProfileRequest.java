package com.ooad.portal.application.accountmanagement.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating personal/contact or role-allowed profile fields
 * (UC03). Academic fields synchronized from the Training System are excluded so
 * students and lecturers cannot modify them ([2] §3.3.4).
 *
 * @author Hieu
 */
public record UpdateProfileRequest(
		@NotBlank(message = "Họ và tên không được để trống") @Size(max = 150, message = "Họ và tên không được vượt quá 150 ký tự") String fullName,
		@Size(max = 30, message = "Số điện thoại không được vượt quá 30 ký tự") @Pattern(regexp = "^\\s*$|^[0-9+()\\-\\s]{8,20}$", message = "Số điện thoại không đúng định dạng") String phone,
		@Size(max = 255, message = "Tên doanh nghiệp không được vượt quá 255 ký tự") String companyName,
		@Size(max = 150, message = "Tên người đại diện không được vượt quá 150 ký tự") String representativeName,
		@Size(max = 255, message = "Website không được vượt quá 255 ký tự") String website,
		@Size(max = 5000, message = "Mô tả không được vượt quá 5000 ký tự") String description,
		@Size(max = 150, message = "Phòng ban không được vượt quá 150 ký tự") String department) {
}
