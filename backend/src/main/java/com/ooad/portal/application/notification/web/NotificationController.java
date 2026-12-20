package com.ooad.portal.application.notification.web;

import com.ooad.portal.application.notification.dto.NotificationResponse;
import com.ooad.portal.application.notification.dto.NotificationUnreadCountResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.PageResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationRecord;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints allowing authenticated portal users to list notifications,
 * query unread badge counts, and mark notifications as read.
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

	private static final int MAX_PAGE_SIZE = 100;

	private final INotificationService notificationService;

	public NotificationController(INotificationService notificationService) {
		this.notificationService = notificationService;
	}

	@GetMapping
	public ApiResponse<PageResponse<NotificationResponse>> listMyNotifications(
			@AuthenticationPrincipal PortalUserPrincipal principal, @RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
		Page<NotificationResponse> mapped = notificationService
				.getUserNotifications(principal.userId(), PageRequest.of(safePage, safeSize))
				.map(NotificationResponse::from);
		return ApiResponse.ok("Lấy danh sách thông báo thành công", PageResponse.from(mapped));
	}

	@GetMapping("/unread-count")
	public ApiResponse<NotificationUnreadCountResponse> getUnreadCount(
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		long unread = notificationService.countUnread(principal.userId());
		return ApiResponse.ok("Lấy số thông báo chưa đọc thành công", new NotificationUnreadCountResponse(unread));
	}

	@PatchMapping("/{id}/read")
	public ApiResponse<NotificationResponse> markAsRead(@PathVariable Long id,
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		NotificationRecord updated = notificationService.markAsRead(id, principal.userId());
		return ApiResponse.ok("Đã đánh dấu thông báo là đã đọc", NotificationResponse.from(updated));
	}

	@PatchMapping("/read-all")
	public ApiResponse<Map<String, Integer>> markAllAsRead(@AuthenticationPrincipal PortalUserPrincipal principal) {
		int updatedCount = notificationService.markAllAsRead(principal.userId());
		return ApiResponse.ok("Đã đánh dấu tất cả thông báo là đã đọc", Map.of("updatedCount", updatedCount));
	}
}
