package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import java.time.Instant;

/**
 * Response DTO representing a class-specific {@link AssignmentMilestone} cloned
 * from an enterprise template milestone (UC13, P1-06).
 *
 * @author @Sonsiunhan
 */
public record AssignmentMilestoneResponse(Long id, Long sourceMilestoneId, String title, String deliverableDescription,
		int orderIndex, Instant dueAt, int maxSubmissions) {

	public static AssignmentMilestoneResponse from(AssignmentMilestone milestone) {
		Long sourceId = milestone.getSourceMilestone() != null ? milestone.getSourceMilestone().getId() : null;
		return new AssignmentMilestoneResponse(milestone.getId(), sourceId, milestone.getTitle(),
				milestone.getDeliverableDescription(), milestone.getOrderIndex(), milestone.getDueAt(),
				milestone.getMaxSubmissions());
	}
}
