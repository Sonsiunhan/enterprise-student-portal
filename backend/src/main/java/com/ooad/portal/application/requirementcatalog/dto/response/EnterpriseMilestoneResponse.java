package com.ooad.portal.application.requirementcatalog.dto.response;

import com.ooad.portal.domain.requirementmanagement.Milestone;

/**
 * Immutable API response representing a template milestone of an enterprise
 * requirement (UC09).
 *
 * @author Hieu
 */
public record EnterpriseMilestoneResponse(Long id, String title, String deliverableDescription, int orderIndex,
		int dueOffsetDays) {

	public static EnterpriseMilestoneResponse from(Milestone milestone) {
		return new EnterpriseMilestoneResponse(milestone.getId(), milestone.getTitle(),
				milestone.getDeliverableDescription(), milestone.getOrderIndex(), milestone.getDueOffsetDays());
	}
}
