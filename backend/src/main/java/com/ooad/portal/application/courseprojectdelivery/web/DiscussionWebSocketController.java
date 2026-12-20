package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.IProjectWorkspace;
import com.ooad.portal.application.courseprojectdelivery.dto.request.PostCommentRequest;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

/**
 * Bidirectional STOMP WebSocket controller receiving real-time discussion
 * comments at {@code /app/channels/{channelId}/comments} and delegating
 * Persist-before-Publish processing to {@link IProjectWorkspace} ({@code [7]}
 * {@code DiscussionWebSocketController}, UC15).
 *
 * @author @Sonsiunhan
 */
@Controller
public class DiscussionWebSocketController {

	private final IProjectWorkspace projectWorkspace;

	public DiscussionWebSocketController(IProjectWorkspace projectWorkspace) {
		this.projectWorkspace = projectWorkspace;
	}

	@MessageMapping("/channels/{channelId}/comments")
	public void handleIncomingComment(@DestinationVariable Long channelId, @Valid @Payload PostCommentRequest request,
			Principal principal) {
		if (!(principal instanceof Authentication auth)
				|| !(auth.getPrincipal() instanceof PortalUserPrincipal userPrincipal)) {
			throw new BusinessException(ErrorCode.UNAUTHORIZED, "Phiên WebSocket chưa được xác thực");
		}
		projectWorkspace.postComment(userPrincipal.userId(), userPrincipal.roleCode(), channelId, request);
	}
}
