package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.IProjectWorkspace;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SubmitDeliverableRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateMilestoneProgressRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupMilestoneWorkspaceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneProgressResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.SubmissionResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling milestone progress tracking and versioned
 * deliverable submissions ({@code [7]} {@code SubmissionProgressHandler},
 * UC17).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1")
public class SubmissionProgressHandler {

	private final IProjectWorkspace projectWorkspace;

	public SubmissionProgressHandler(IProjectWorkspace projectWorkspace) {
		this.projectWorkspace = projectWorkspace;
	}

	@GetMapping("/groups/{groupId:\\d+}/milestones")
	@PreAuthorize("hasAnyAuthority('SUBMISSION_MANAGE', 'ASSIGNMENT_MANAGE', 'EVALUATION_VIEW', 'REQUIREMENT_MANAGE')")
	public ApiResponse<List<GroupMilestoneWorkspaceResponse>> getGroupMilestones(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long groupId) {
		return ApiResponse.ok("Lấy tiến độ và lịch sử bài nộp của nhóm thành công",
				projectWorkspace.getGroupMilestones(principal.userId(), principal.roleCode(), groupId));
	}

	@PatchMapping("/milestones/{milestoneId:\\d+}/progress")
	@PreAuthorize("hasAuthority('SUBMISSION_MANAGE')")
	public ApiResponse<MilestoneProgressResponse> updateMilestoneProgress(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long milestoneId,
			@Valid @RequestBody UpdateMilestoneProgressRequest request) {
		return ApiResponse.ok("Cập nhật tiến độ mốc bài tập thành công",
				projectWorkspace.updateMilestoneProgress(principal.userId(), milestoneId, request));
	}

	@PostMapping("/milestones/{milestoneId:\\d+}/submissions")
	@PreAuthorize("hasAuthority('SUBMISSION_MANAGE')")
	public ResponseEntity<ApiResponse<SubmissionResponse>> submitDeliverable(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long milestoneId,
			@Valid @RequestBody SubmitDeliverableRequest request,
			@RequestHeader(value = "Idempotency-Key", required = false) String headerIdempotencyKey) {
		SubmissionResponse submission = projectWorkspace.submitDeliverable(principal.userId(), milestoneId, request,
				headerIdempotencyKey);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Nộp phiên bản sản phẩm thành công", submission));
	}
}
