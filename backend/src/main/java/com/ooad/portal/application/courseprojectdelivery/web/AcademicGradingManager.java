package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import com.ooad.portal.application.auditandmonitoring.dto.response.ExportResult;
import com.ooad.portal.application.courseprojectdelivery.IProjectEvaluation;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ExtendMilestoneDeadlineRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentMilestoneResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing lecturer class-milestone deadline extensions and
 * CSV/XLSX assignment grade summary exports (UC14, P1-06, [7]).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/lecturer")
public class AcademicGradingManager {

	private final IProjectEvaluation projectEvaluation;

	public AcademicGradingManager(IProjectEvaluation projectEvaluation) {
		this.projectEvaluation = projectEvaluation;
	}

	/**
	 * Extends the submission deadline on a class-specific milestone without
	 * modifying the enterprise template milestone or other classes.
	 *
	 * @author @Sonsiunhan
	 */
	@PatchMapping("/milestones/{milestoneId}/deadline")
	@PreAuthorize("hasAuthority('ASSIGNMENT_MANAGE')")
	public ApiResponse<AssignmentMilestoneResponse> extendMilestoneDeadline(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long milestoneId,
			@Valid @RequestBody ExtendMilestoneDeadlineRequest request) {
		AssignmentMilestoneResponse updated = projectEvaluation.extendDeadline(principal.userId(), milestoneId,
				request);
		return ApiResponse.ok("Gia hạn thời hạn nộp bài cho mốc lớp học phần thành công", updated);
	}

	/**
	 * Exports a consolidated CSV or XLSX grade summary across all active groups in
	 * an assignment.
	 *
	 * @author @Sonsiunhan
	 */
	@GetMapping("/assignments/{assignmentId}/grades/export")
	@PreAuthorize("hasAuthority('ACADEMIC_GRADING')")
	public ResponseEntity<byte[]> exportAssignmentGrades(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long assignmentId, @RequestParam(defaultValue = "CSV") ExportFormat format) {
		ExportResult result = projectEvaluation.exportGrades(principal.userId(), assignmentId, format);

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.parseMediaType(result.contentType()));
		headers.setContentDisposition(ContentDisposition.attachment().filename(result.fileName()).build());
		headers.set("X-Export-Record-Count", Integer.toString(result.recordCount()));

		return ResponseEntity.ok().headers(headers).body(result.content());
	}
}
