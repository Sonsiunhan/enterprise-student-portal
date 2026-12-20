package com.ooad.portal.application.requirementcatalog.dto.request;

import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/**
 * Request payload for creating a new enterprise project requirement along with
 * its template milestones (UC09).
 *
 * @author Hieu
 */
public record CreateRequirementRequest(
		@NotBlank(message = "Tiêu đề yêu cầu không được để trống") @Size(max = 255, message = "Tiêu đề yêu cầu không được vượt quá 255 ký tự") String title,
		@Size(max = 5000, message = "Mục tiêu không được vượt quá 5000 ký tự") String objective,
		@NotBlank(message = "Mô tả chi tiết bài toán không được để trống") String description,
		@Size(max = 100, message = "Lĩnh vực không được vượt quá 100 ký tự") String domainTag,
		@Size(max = 255, message = "Công nghệ yêu cầu không được vượt quá 255 ký tự") String techStack,
		RequirementStatus status, Instant registrationDeadline, Instant overallDeadline,
		@NotEmpty(message = "Yêu cầu dự án phải có ít nhất 1 mốc thực hiện") @Valid List<MilestoneItemRequest> milestones) {
}
