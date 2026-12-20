package com.ooad.portal.application.requirementcatalog.dto.request;

import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for transitioning an enterprise requirement along its
 * {@code DRAFT -> PUBLISHED -> CLOSED} lifecycle (UC09).
 *
 * @author Hieu
 */
public record UpdateRequirementStatusRequest(
		@NotNull(message = "Trạng thái yêu cầu không được để trống") RequirementStatus status) {
}
