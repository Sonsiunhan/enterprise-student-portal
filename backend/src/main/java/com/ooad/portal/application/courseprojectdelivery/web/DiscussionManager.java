package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.IProjectWorkspace;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ModerateCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.OpenChannelRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.PostCommentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionChannelResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.DiscussionCommentResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling 4-channel discussion opening, ordered comment
 * history / reconnect replay, posting, and soft-delete moderation ({@code [7]}
 * {@code DiscussionManager}, UC15).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/discussions")
public class DiscussionManager {

	private static final int MAX_PAGE_SIZE = 100;

	private final IProjectWorkspace projectWorkspace;

	public DiscussionManager(IProjectWorkspace projectWorkspace) {
		this.projectWorkspace = projectWorkspace;
	}

	@PostMapping("/channels")
	@PreAuthorize("hasAnyAuthority('DISCUSSION_PARTICIPATE', 'DISCUSSION_MODERATE')")
	public ApiResponse<DiscussionChannelResponse> openOrGetChannel(
			@AuthenticationPrincipal PortalUserPrincipal principal, @Valid @RequestBody OpenChannelRequest request) {
		return ApiResponse.ok("Mở kênh thảo luận thành công",
				projectWorkspace.openOrGetChannel(principal.userId(), principal.roleCode(), request));
	}

	@GetMapping("/channels/{channelId:\\d+}/comments")
	@PreAuthorize("hasAnyAuthority('DISCUSSION_PARTICIPATE', 'DISCUSSION_MODERATE')")
	public ApiResponse<PageResponse<DiscussionCommentResponse>> getChannelComments(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long channelId,
			@RequestParam(required = false) Long afterSequence, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "50") int size) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
		return ApiResponse.ok("Lấy danh sách bình luận thành công",
				projectWorkspace.getChannelComments(principal.userId(), principal.roleCode(), channelId, afterSequence,
						PageRequest.of(safePage, safeSize)));
	}

	@PostMapping("/channels/{channelId:\\d+}/comments")
	@PreAuthorize("hasAuthority('DISCUSSION_PARTICIPATE')")
	public ResponseEntity<ApiResponse<DiscussionCommentResponse>> postComment(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long channelId,
			@Valid @RequestBody PostCommentRequest request) {
		DiscussionCommentResponse created = projectWorkspace.postComment(principal.userId(), principal.roleCode(),
				channelId, request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Gửi bình luận thành công", created));
	}

	@PatchMapping("/comments/{commentId:\\d+}/moderate")
	@PreAuthorize("hasAuthority('DISCUSSION_MODERATE')")
	public ApiResponse<DiscussionCommentResponse> moderateComment(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long commentId,
			@Valid @RequestBody ModerateCommentRequest request) {
		return ApiResponse.ok("Kiểm duyệt ẩn bình luận thành công",
				projectWorkspace.moderateComment(principal.userId(), principal.roleCode(), commentId, request));
	}
}
