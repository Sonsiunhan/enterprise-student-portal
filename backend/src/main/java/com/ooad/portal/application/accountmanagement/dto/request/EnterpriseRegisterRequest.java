package com.ooad.portal.application.accountmanagement.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Public registration request payload submitted by an enterprise partner
 * (UC02).
 *
 * @author @Sonsiunhan
 */
public record EnterpriseRegisterRequest(
		@NotBlank(message = "Email không được để trống") @Email(message = "Email không đúng định dạng") @Size(max = 255) String email,
		@NotBlank(message = "Mật khẩu không được để trống") @Size(min = 8, max = 100, message = "Mật khẩu phải từ 8 đến 100 ký tự") String password,
		@NotBlank(message = "Họ tên người phụ trách không được để trống") @Size(max = 150) String fullName,
		@Size(max = 30) String phone,
		@NotBlank(message = "Tên doanh nghiệp không được để trống") @Size(max = 255) String companyName,
		@NotBlank(message = "Mã số thuế không được để trống") @Size(max = 50) String taxCode,
		@NotBlank(message = "Tên người đại diện không được để trống") @Size(max = 150) String representativeName,
		@Size(max = 255) String website, String description,
		@NotNull(message = "Vui lòng đính kèm tệp minh chứng pháp lý") Long proofFileId) {
}
