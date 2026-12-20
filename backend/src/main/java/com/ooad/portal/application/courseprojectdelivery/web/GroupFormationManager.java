package com.ooad.portal.application.courseprojectdelivery.web;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.request.CreateGroupRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.InviteMemberRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.RespondInvitationRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.TransferLeaderRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupInvitationResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.StudentGroupResponse;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller handling student group creation, invitations, membership
 * lifecycle, leadership transfer, and disbanding ({@code [7]}
 * {@code GroupFormationManager}, UC16).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/groups")
public class GroupFormationManager {

	private final ICourseDelivery courseDelivery;

	public GroupFormationManager(ICourseDelivery courseDelivery) {
		this.courseDelivery = courseDelivery;
	}

	@PostMapping
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ResponseEntity<ApiResponse<StudentGroupResponse>> createGroup(
			@AuthenticationPrincipal PortalUserPrincipal principal, @Valid @RequestBody CreateGroupRequest request) {
		StudentGroupResponse created = courseDelivery.createGroup(principal.userId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Tạo nhóm sinh viên thành công", created));
	}

	@GetMapping("/my")
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ApiResponse<List<StudentGroupResponse>> listMyGroups(@AuthenticationPrincipal PortalUserPrincipal principal,
			@RequestParam(required = false) Long assignmentId) {
		return ApiResponse.ok("Lấy danh sách nhóm của bạn thành công",
				courseDelivery.listMyGroups(principal.userId(), assignmentId));
	}

	@GetMapping("/{groupId:\\d+}")
	@PreAuthorize("hasAnyAuthority('GROUP_MANAGE', 'ASSIGNMENT_MANAGE')")
	public ApiResponse<StudentGroupResponse> getGroupDetail(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long groupId) {
		return ApiResponse.ok("Lấy chi tiết nhóm sinh viên thành công",
				courseDelivery.getGroupDetail(principal.userId(), groupId));
	}

	@PostMapping("/{groupId:\\d+}/invitations")
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ResponseEntity<ApiResponse<GroupInvitationResponse>> inviteMember(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long groupId,
			@Valid @RequestBody InviteMemberRequest request) {
		GroupInvitationResponse invitation = courseDelivery.inviteMember(principal.userId(), groupId, request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Gửi lời mời tham gia nhóm thành công", invitation));
	}

	@GetMapping("/invitations/me")
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ApiResponse<List<GroupInvitationResponse>> listMyPendingInvitations(
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		return ApiResponse.ok("Lấy danh sách lời mời vào nhóm thành công",
				courseDelivery.listMyPendingInvitations(principal.userId()));
	}

	@PatchMapping("/invitations/{invitationId:\\d+}/respond")
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ApiResponse<GroupInvitationResponse> respondToInvitation(
			@AuthenticationPrincipal PortalUserPrincipal principal, @PathVariable Long invitationId,
			@Valid @RequestBody RespondInvitationRequest request) {
		return ApiResponse.ok("Phản hồi lời mời tham gia nhóm thành công",
				courseDelivery.respondToInvitation(principal.userId(), invitationId, request));
	}

	@DeleteMapping("/{groupId:\\d+}/members/me")
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ApiResponse<Void> leaveGroup(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long groupId) {
		courseDelivery.leaveGroup(principal.userId(), groupId);
		return ApiResponse.ok("Rời nhóm sinh viên thành công", null);
	}

	@PatchMapping("/{groupId:\\d+}/leader")
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ApiResponse<StudentGroupResponse> transferLeader(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long groupId, @Valid @RequestBody TransferLeaderRequest request) {
		return ApiResponse.ok("Chuyển quyền trưởng nhóm thành công",
				courseDelivery.transferLeader(principal.userId(), groupId, request));
	}

	@DeleteMapping("/{groupId:\\d+}")
	@PreAuthorize("hasAuthority('GROUP_MANAGE')")
	public ApiResponse<StudentGroupResponse> disbandGroup(@AuthenticationPrincipal PortalUserPrincipal principal,
			@PathVariable Long groupId) {
		return ApiResponse.ok("Giải tán nhóm sinh viên thành công",
				courseDelivery.disbandGroup(principal.userId(), groupId));
	}
}
