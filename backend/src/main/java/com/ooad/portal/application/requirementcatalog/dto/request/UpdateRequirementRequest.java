package com.ooad.portal.application.requirementcatalog.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Request payload for updating an enterprise requirement and optionally
 * replacing its template milestones (UC09).
 *
 * @author Hieu
 */
public record UpdateRequirementRequest(
		@NotBlank(message = "Tiêu đề yêu cầu không được để trống") @Size(max = 255, message = "Tiêu đề yêu cầu không được vượt quá 255 ký tự") String title,
		@Size(max = 5000, message = "Mục tiêu không được vượt quá 5000 ký tự") String objective,
		@NotBlank(message = "Mô tả chi tiết bài toán không được để trống") String description,
		@Size(max = 100, message = "Lĩnh vực không được vượt quá 100 ký tự") String domainTag,
		@Size(max = 255, message = "Công nghệ yêu cầu không được vượt quá 255 ký tự") String techStack,
		Instant registrationDeadline, Instant overallDeadline, @Valid List<MilestoneItemRequest> milestones) {
}
