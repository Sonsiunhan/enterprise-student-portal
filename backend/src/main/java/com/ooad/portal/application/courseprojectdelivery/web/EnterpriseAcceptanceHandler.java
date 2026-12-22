package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.IProjectEvaluation;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SaveAcceptanceRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AcceptanceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.EnterpriseSubmissionResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/v1/enterprise")
@PreAuthorize("hasAuthority('ENTERPRISE_ACCEPTANCE')")
public class EnterpriseAcceptanceHandler {
	private final IProjectEvaluation projectEvaluation;
	public EnterpriseAcceptanceHandler(IProjectEvaluation projectEvaluation) {
		this.projectEvaluation = projectEvaluation;
	}

	@GetMapping("/milestones/{milestoneId}/submissions")
	public ApiResponse<List<EnterpriseSubmissionResponse>> getEnterpriseSubmissions(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long milestoneId) {
		return ApiResponse.ok("Danh sách bài nộp mới nhất",
				projectEvaluation.getEnterpriseSubmissions(principal.userId(), milestoneId));
	}

	@PostMapping("/submissions/{submissionId}/acceptance")
	public ApiResponse<AcceptanceResponse> saveAcceptance(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long submissionId, @Valid @RequestBody SaveAcceptanceRequest request) {
		return ApiResponse.ok("Đã lưu kết quả nghiệm thu",
				projectEvaluation.saveAcceptance(principal.userId(), submissionId, request));
	}
}
