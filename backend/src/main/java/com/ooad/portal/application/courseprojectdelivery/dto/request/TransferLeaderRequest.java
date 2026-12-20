package com.ooad.portal.application.courseprojectdelivery.dto.request;

import jakarta.validation.constraints.NotNull;

/**
 * Request payload for transferring group leadership to another active group
 * member (UC16, P1-07).
 *
 * @author @Sonsiunhan
 */
public record TransferLeaderRequest(
		@NotNull(message = "Mã sinh viên trưởng nhóm mới không được để trống") Long newLeaderStudentId) {
}
