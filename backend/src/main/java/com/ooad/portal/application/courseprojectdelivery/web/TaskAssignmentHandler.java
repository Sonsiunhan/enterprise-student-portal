package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignTaskRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateAssignmentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerClassResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling lecturer class listing and project task assignment,
 * customization, and cancellation ({@code [7]} {@code TaskAssignmentHandler},
 * UC13).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/lecturer")
public class TaskAssignmentHandler {

	private final ICourseDelivery courseDelivery;

	public TaskAssignmentHandler(ICourseDelivery courseDelivery) {
		this.courseDelivery = courseDelivery;
	}

	@GetMapping("/classes")
	@PreAuthorize("hasAuthority('ASSIGNMENT_MANAGE')")
	public ApiResponse<List<LecturerClassResponse>> listMyClasses(
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		return ApiResponse.ok("Lấy danh sách lớp học phần phụ trách thành công",
				courseDelivery.listLecturerClasses(principal.userId()));
	}

	@GetMapping("/assignments")
	@PreAuthorize("hasAuthority('ASSIGNMENT_MANAGE')")
	public ApiResponse<List<AssignmentResponse>> listMyAssignments(
			@AuthenticationPrincipal PortalUserPrincipal principal, @RequestParam(required = false) Long courseClassId,
			@RequestParam(required = false) AssignmentStatus status) {
		return ApiResponse.ok("Lấy danh sách bài tập lớp học phần thành công",
				courseDelivery.listLecturerAssignments(principal.userId(), courseClassId, status));
	}

	@GetMapping("/assignments/{id}")
	@PreAuthorize("hasAuthority('ASSIGNMENT_MANAGE')")
	public ApiResponse<AssignmentResponse> getAssignmentDetail(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long id) {
		return ApiResponse.ok("Lấy chi tiết bài tập lớp học phần thành công",
				courseDelivery.getLecturerAssignment(principal.userId(), id));
	}

	@PostMapping("/assignments")
	@PreAuthorize("hasAuthority('ASSIGNMENT_MANAGE')")
	public ResponseEntity<ApiResponse<AssignmentResponse>> assignTask(
			@AuthenticationPrincipal PortalUserPrincipal principal, @Valid @RequestBody AssignTaskRequest request) {
		AssignmentResponse created = courseDelivery.assignTask(principal.userId(), request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Giao bài tập cho lớp học phần thành công", created));
	}

	@PutMapping("/assignments/{id}")
	@PreAuthorize("hasAuthority('ASSIGNMENT_MANAGE')")
	public ApiResponse<AssignmentResponse> updateAssignment(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long id, @Valid @RequestBody UpdateAssignmentRequest request) {
		return ApiResponse.ok("Cập nhật bài tập lớp học phần thành công",
				courseDelivery.updateAssignment(principal.userId(), id, request));
	}

	@DeleteMapping("/assignments/{id}")
	@PreAuthorize("hasAuthority('ASSIGNMENT_MANAGE')")
	public ApiResponse<AssignmentResponse> cancelAssignment(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long id) {
		return ApiResponse.ok("Hủy bài tập lớp học phần thành công",
				courseDelivery.cancelAssignment(principal.userId(), id));
	}
}
