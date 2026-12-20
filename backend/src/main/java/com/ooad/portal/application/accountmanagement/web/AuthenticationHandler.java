package com.ooad.portal.application.accountmanagement.web;

import com.ooad.portal.application.accountmanagement.IAuthentication;
import com.ooad.portal.application.accountmanagement.dto.request.LoginRequest;
import com.ooad.portal.application.accountmanagement.dto.response.AuthResult;
import com.ooad.portal.application.accountmanagement.dto.response.AuthenticatedUserResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling authentication endpoints for {@code UC01}
 * ({@code /api/v1/auth/login}, {@code /logout}, {@code /me}).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthenticationHandler {

	private final IAuthentication authentication;

	public AuthenticationHandler(IAuthentication authentication) {
		this.authentication = authentication;
	}

	/**
	 * Authenticates user credentials and issues a Bearer JWT.
	 *
	 * @author @Sonsiunhan
	 */
	@PostMapping("/login")
	public ResponseEntity<ApiResponse<AuthResult>> login(@Valid @RequestBody LoginRequest request) {
		AuthResult result = authentication.login(request);
		return ResponseEntity.ok(ApiResponse.ok("Đăng nhập thành công", result));
	}

	@PostMapping("/logout")
	public ResponseEntity<ApiResponse<Void>> logout(
			@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader) {
		authentication.logout(authorizationHeader);
		return ResponseEntity.ok(ApiResponse.ok("Đăng xuất thành công", null));
	}

	@GetMapping("/me")
	public ResponseEntity<ApiResponse<AuthenticatedUserResponse>> me(
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		AuthenticatedUserResponse user = authentication.getCurrentUser(principal.userId());
		return ResponseEntity.ok(ApiResponse.ok(user));
	}
}
