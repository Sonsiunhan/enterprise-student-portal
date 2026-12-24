package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes enrolled class assignments for students (even prior to group
 * formation) and enterprise-linked class assignments for class-wide
 * collaboration (UC15, UC16).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1")
public class StudentAssignmentHandler {

	private final ICourseDelivery courseDelivery;

	public StudentAssignmentHandler(ICourseDelivery courseDelivery) {
		this.courseDelivery = courseDelivery;
	}

	@GetMapping("/student/assignments")
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ApiResponse<List<AssignmentResponse>> listMyAssignments(
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		return ApiResponse.ok("Lấy danh sách bài tập lớp học phần thành công",
				courseDelivery.listStudentAssignments(principal.userId()));
	}

	@GetMapping("/enterprise/assignments")
	@PreAuthorize("hasAuthority('REQUIREMENT_MANAGE')")
	public ApiResponse<List<AssignmentResponse>> listEnterpriseAssignments(
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		return ApiResponse.ok("Lấy danh sách bài tập lớp liên kết thành công",
				courseDelivery.listEnterpriseAssignments(principal.userId()));
	}
}
