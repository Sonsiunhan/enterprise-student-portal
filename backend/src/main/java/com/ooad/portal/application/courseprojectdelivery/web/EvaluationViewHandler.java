package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.IProjectEvaluation;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneEvaluationResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/v1/student")
@PreAuthorize("hasAuthority('EVALUATION_VIEW')")
public class EvaluationViewHandler {
	private final IProjectEvaluation projectEvaluation;
	public EvaluationViewHandler(IProjectEvaluation projectEvaluation) {
		this.projectEvaluation = projectEvaluation;
	}

	@GetMapping("/groups/{groupId}/evaluations")
	public ApiResponse<List<MilestoneEvaluationResponse>> getGroupEvaluations(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long groupId) {
		return ApiResponse.ok("Kết quả đánh giá theo mốc",
				projectEvaluation.getGroupEvaluations(principal.userId(), groupId));
	}
}
