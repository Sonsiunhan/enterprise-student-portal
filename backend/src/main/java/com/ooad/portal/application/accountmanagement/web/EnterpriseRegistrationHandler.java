package com.ooad.portal.application.accountmanagement.web;

import com.ooad.portal.application.accountmanagement.IAccountAdministration;
import com.ooad.portal.application.accountmanagement.dto.request.EnterpriseRegisterRequest;
import com.ooad.portal.application.accountmanagement.dto.response.EnterpriseProfileResponse;
import com.ooad.portal.common.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST handler for enterprise partner registration ({@code [7]}
 * {@code EnterpriseRegistrationHandler}, UC02).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/enterprises")
public class EnterpriseRegistrationHandler {

	private final IAccountAdministration accountAdministration;

	public EnterpriseRegistrationHandler(IAccountAdministration accountAdministration) {
		this.accountAdministration = accountAdministration;
	}

	@PostMapping("/register")
	public ResponseEntity<ApiResponse<EnterpriseProfileResponse>> registerEnterprise(
			@Valid @RequestBody EnterpriseRegisterRequest request) {
		EnterpriseProfileResponse created = accountAdministration.registerEnterprise(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse
				.ok("Đăng ký tài khoản doanh nghiệp thành công, vui lòng chờ Quản trị viên xác minh", created));
	}
}
