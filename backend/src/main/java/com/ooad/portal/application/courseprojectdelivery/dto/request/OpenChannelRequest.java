package com.ooad.portal.application.courseprojectdelivery.dto.request;

import com.ooad.portal.domain.communication.ChannelType;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload to open or retrieve one of the 4 role-scoped discussion
 * channels (UC15).
 *
 * @author @Sonsiunhan
 */
public record OpenChannelRequest(@NotNull(message = "Loại kênh thảo luận không được để trống") ChannelType channelType,
		@NotNull(message = "Mã đối tượng gắn với kênh thảo luận không được để trống") Long targetId) {
}
