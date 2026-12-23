package com.ooad.portal.application.auditandsync.web;

import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.services.academicintegration.IAcademicIntegration;
import com.ooad.portal.services.academicintegration.dto.response.SyncJobAccepted;
import com.ooad.portal.services.academicintegration.dto.response.SyncResult;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing academic semester synchronization endpoints for
 * administrators (UC19, [7], [10]).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/admin/academic-sync")
public class AcademicDataSyncHandler {

	private final IAcademicIntegration academicIntegration;

	public AcademicDataSyncHandler(IAcademicIntegration academicIntegration) {
		this.academicIntegration = academicIntegration;
	}

	/**
	 * Triggers atomic academic data synchronization for the specified semester.
	 *
	 * @author @Sonsiunhan
	 */
	@PostMapping
	@PreAuthorize("hasAuthority('ACADEMIC_SYNC')")
	public ApiResponse<SyncResult> syncAcademicData(@RequestParam String semester,
			@AuthenticationPrincipal PortalUserPrincipal principal, HttpServletRequest request) {
		Long actorId = principal != null ? principal.userId() : null;
		String sourceIp = resolveSourceIp(request);
		SyncResult result = academicIntegration.syncAcademicData(semester, actorId, sourceIp);
		return ApiResponse.ok("Đồng bộ dữ liệu đào tạo thành công", result);
	}

	/**
	 * Enqueues an asynchronous academic data synchronization job onto Kafka
	 * ({@code academic.sync.jobs}) for background execution by
	 * {@code AcademicSyncWorkerProcess} ([9], [10]).
	 *
	 * @author @Sonsiunhan
	 */
	@PostMapping("/async")
	@ResponseStatus(HttpStatus.ACCEPTED)
	@PreAuthorize("hasAuthority('ACADEMIC_SYNC')")
	public ApiResponse<SyncJobAccepted> enqueueAcademicSync(@RequestParam String semester,
			@AuthenticationPrincipal PortalUserPrincipal principal, HttpServletRequest request) {
		Long actorId = principal != null ? principal.userId() : null;
		String sourceIp = resolveSourceIp(request);
		SyncJobAccepted accepted = academicIntegration.enqueueSyncJob(semester, actorId, sourceIp);
		return ApiResponse.ok("Đã tiếp nhận yêu cầu đồng bộ dữ liệu đào tạo bất đồng bộ", accepted);
	}

	/**
	 * Lists available semesters exposed by the external training system.
	 *
	 * @author @Sonsiunhan
	 */
	@GetMapping("/semesters")
	@PreAuthorize("hasAuthority('ACADEMIC_SYNC')")
	public ApiResponse<List<String>> listAvailableSemesters() {
		return ApiResponse.ok("Lấy danh sách học kỳ khả dụng thành công", academicIntegration.listAvailableSemesters());
	}

	/**
	 * Returns recent completed academic synchronization summaries.
	 *
	 * @author @Sonsiunhan
	 */
	@GetMapping("/history")
	@PreAuthorize("hasAuthority('ACADEMIC_SYNC')")
	public ApiResponse<List<SyncResult>> getRecentSyncHistory() {
		return ApiResponse.ok("Lấy lịch sử đồng bộ đào tạo thành công", academicIntegration.getRecentSyncHistory());
	}

	private String resolveSourceIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}
}
