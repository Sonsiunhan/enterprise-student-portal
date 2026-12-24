package com.ooad.portal.application.courseprojectdelivery;

import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignTaskRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.CreateGroupRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.InviteMemberRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.RespondInvitationRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.TransferLeaderRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateAssignmentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GroupInvitationResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerClassResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.RequirementReceptionResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.StudentGroupResponse;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import java.util.List;

/**
 * Public subsystem interface for requirement reception, course assignment, and
 * student group delivery workflows ({@code [7]} {@code ICourseDelivery}, UC12,
 * UC13, UC16).
 *
 * @author Hieu
 * @author @Sonsiunhan
 */
public interface ICourseDelivery {

	RequirementReceptionResponse receiveRequirement(Long requirementId, Long lecturerUserId,
			ReceiveRequirementRequest request);

	void cancelReception(Long requirementId, Long lecturerUserId);

	List<RequirementReceptionResponse> listReceivedRequirements(Long lecturerUserId);

	/**
	 * Lists all academic course classes taught by the authenticated lecturer
	 * (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	List<LecturerClassResponse> listLecturerClasses(Long lecturerUserId);

	/**
	 * Lists class assignments created by the lecturer, optionally filtered by class
	 * and status (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	List<AssignmentResponse> listLecturerAssignments(Long lecturerUserId, Long courseClassId, AssignmentStatus status);

	/**
	 * Retrieves detail of a single class assignment owned by the lecturer including
	 * cloned milestones (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	AssignmentResponse getLecturerAssignment(Long lecturerUserId, Long assignmentId);

	default List<AssignmentResponse> listStudentAssignments(Long studentUserId) {
		return List.of();
	}

	default List<AssignmentResponse> listEnterpriseAssignments(Long enterpriseUserId) {
		return List.of();
	}

	/**
	 * Assigns an adopted requirement to a lecturer's course class, cloning template
	 * milestones into independent class milestones and notifying enrolled students
	 * via Kafka (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	AssignmentResponse assignTask(Long lecturerUserId, AssignTaskRequest request);

	/**
	 * Updates an active class assignment's configuration and class-specific
	 * milestones without altering source enterprise milestones (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	AssignmentResponse updateAssignment(Long lecturerUserId, Long assignmentId, UpdateAssignmentRequest request);

	/**
	 * Cancels an active class assignment only when no student group has submitted
	 * any deliverable yet, and notifies enrolled students (UC13).
	 *
	 * @author @Sonsiunhan
	 */
	AssignmentResponse cancelAssignment(Long lecturerUserId, Long assignmentId);

	/**
	 * Creates a new student group for an active assignment, registering the creator
	 * as leader and first member (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	StudentGroupResponse createGroup(Long studentUserId, CreateGroupRequest request);

	/**
	 * Retrieves group details including members and pending invitations (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	StudentGroupResponse getGroupDetail(Long requesterUserId, Long groupId);

	/**
	 * Lists active groups of the authenticated student, optionally scoped to a
	 * single assignment (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	List<StudentGroupResponse> listMyGroups(Long studentUserId, Long assignmentId);

	/**
	 * Invites an enrolled classmate to join an active group and emits a Kafka
	 * notification (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	GroupInvitationResponse inviteMember(Long leaderUserId, Long groupId, InviteMemberRequest request);

	/**
	 * Lists active, unexpired pending invitations for the authenticated student
	 * (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	List<GroupInvitationResponse> listMyPendingInvitations(Long studentUserId);

	/**
	 * Accepts or declines a pending group invitation and notifies the group leader
	 * via Kafka (UC16).
	 *
	 * @author @Sonsiunhan
	 */
	GroupInvitationResponse respondToInvitation(Long studentUserId, Long invitationId,
			RespondInvitationRequest request);

	/**
	 * Removes a regular member from an active group; blocks leaders when other
	 * members remain (UC16, P1-07).
	 *
	 * @author @Sonsiunhan
	 */
	void leaveGroup(Long studentUserId, Long groupId);

	/**
	 * Transfers group leadership to another active member of the same group (UC16,
	 * P1-07).
	 *
	 * @author @Sonsiunhan
	 */
	StudentGroupResponse transferLeader(Long leaderUserId, Long groupId, TransferLeaderRequest request);

	/**
	 * Disbands an active group when only the leader remains and no submissions have
	 * been made (UC16, P1-07).
	 *
	 * @author @Sonsiunhan
	 */
	StudentGroupResponse disbandGroup(Long leaderUserId, Long groupId);
}
