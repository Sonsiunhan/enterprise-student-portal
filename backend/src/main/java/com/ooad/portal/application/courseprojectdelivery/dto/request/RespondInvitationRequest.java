package com.ooad.portal.application.courseprojectdelivery.dto.request;

import com.ooad.portal.domain.classandgroup.InvitationStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for accepting or declining a pending group invitation (UC16).
 *
 * @author @Sonsiunhan
 */
public record RespondInvitationRequest(
		@NotNull(message = "Quyết định phản hồi lời mời không được để trống") InvitationStatus decision) {
}
