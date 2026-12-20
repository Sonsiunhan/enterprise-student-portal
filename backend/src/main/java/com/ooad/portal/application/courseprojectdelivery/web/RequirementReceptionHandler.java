package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.RequirementReceptionResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling lecturer requirement adoption, listing adopted
 * requirements, and cancelling adoption prior to class assignment ({@code [7]}
 * {@code RequirementReceptionHandler}, UC12).
 *
 * @author Hieu
 */
@RestController
@RequestMapping("/api/v1/requirements")
public class RequirementReceptionHandler {

	private final ICourseDelivery courseDelivery;

	public RequirementReceptionHandler(ICourseDelivery courseDelivery) {
		this.courseDelivery = courseDelivery;
	}

	@GetMapping("/received")
	@PreAuthorize("hasAuthority('REQUIREMENT_RECEIVE')")
	public ApiResponse<List<RequirementReceptionResponse>> listReceivedRequirements(
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		return ApiResponse.ok("Lấy danh sách yêu cầu đã tiếp nhận thành công",
				courseDelivery.listReceivedRequirements(principal.userId()));
	}

	@PostMapping("/{id}/receive")
	@PreAuthorize("hasAuthority('REQUIREMENT_RECEIVE')")
	public ResponseEntity<ApiResponse<RequirementReceptionResponse>> receiveRequirement(@PathVariable Long id,
			@AuthenticationPrincipal PortalUserPrincipal principal,
			@Valid @RequestBody(required = false) ReceiveRequirementRequest request) {
		RequirementReceptionResponse created = courseDelivery.receiveRequirement(id, principal.userId(), request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Tiếp nhận yêu cầu dự án thành công", created));
	}

	@DeleteMapping("/{id}/receive")
	@PreAuthorize("hasAuthority('REQUIREMENT_RECEIVE')")
	public ApiResponse<Void> cancelReception(@PathVariable Long id,
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		courseDelivery.cancelReception(id, principal.userId());
		return ApiResponse.ok("Hủy tiếp nhận yêu cầu dự án thành công", null);
	}
}
