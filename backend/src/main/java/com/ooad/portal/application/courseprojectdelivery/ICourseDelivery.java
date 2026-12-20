package com.ooad.portal.application.courseprojectdelivery;

import com.ooad.portal.application.courseprojectdelivery.dto.request.AssignTaskRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.UpdateAssignmentRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerClassResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.RequirementReceptionResponse;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import java.util.List;

/**
 * Public subsystem interface for requirement reception, course assignment, and
 * student group delivery workflows ({@code [7]} {@code ICourseDelivery}, UC12,
 * UC13).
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
}
