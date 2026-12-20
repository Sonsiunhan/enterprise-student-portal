package com.ooad.portal.application.courseprojectdelivery.dto.response;

import com.ooad.portal.domain.communication.ChannelType;
import com.ooad.portal.domain.communication.DiscussionChannel;
import java.time.Instant;

/**
 * Response DTO describing an opened role-scoped discussion channel (UC15).
 *
 * @author @Sonsiunhan
 */
public record DiscussionChannelResponse(Long id, ChannelType channelType, Long requirementId, Long assignmentId,
		Long groupId, String title, Instant createdAt) {

	public static DiscussionChannelResponse from(DiscussionChannel channel) {
		Long reqId = channel.getRequirement() != null ? channel.getRequirement().getId() : null;
		Long assignId = channel.getAssignment() != null ? channel.getAssignment().getId() : null;
		Long grpId = channel.getGroup() != null ? channel.getGroup().getId() : null;
		return new DiscussionChannelResponse(channel.getId(), channel.getChannelType(), reqId, assignId, grpId,
				channel.getTitle(), channel.getCreatedAt());
	}
}
