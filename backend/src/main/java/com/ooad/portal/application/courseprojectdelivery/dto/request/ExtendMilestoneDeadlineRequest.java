package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Request payload for extending the deadline of a class-specific
 * {@code AssignmentMilestone} (UC14, P1-06).
 *
 * @author @Sonsiunhan
 */
public record ExtendMilestoneDeadlineRequest(
		@NotNull(message = "Thời hạn nộp bài mới không được để trống") Instant newDueAt,
		@Size(max = 500, message = "Lý do gia hạn tối đa 500 ký tự") String reason) {
}
