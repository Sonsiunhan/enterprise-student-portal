package com.ooad.portal.application.requirementcatalog.dto.response;

import com.ooad.portal.domain.requirementmanagement.Milestone;

/**
 * Immutable API response representing a template milestone in public
 * requirement details (UC11).
 *
 * @author Hieu
 */
public record PublicMilestoneResponse(Long id, String title, String deliverableDescription, int orderIndex,
		int dueOffsetDays) {

	public static PublicMilestoneResponse from(Milestone milestone) {
		return new PublicMilestoneResponse(milestone.getId(), milestone.getTitle(),
				milestone.getDeliverableDescription(), milestone.getOrderIndex(), milestone.getDueOffsetDays());
	}
}
