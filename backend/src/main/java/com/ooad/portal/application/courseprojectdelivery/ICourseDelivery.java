package com.ooad.portal.application.courseprojectdelivery;

import com.ooad.portal.application.courseprojectdelivery.dto.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.RequirementReceptionResponse;
import java.util.List;

/**
 * Public subsystem interface for requirement reception, course assignment, and
 * student group delivery workflows ({@code [7]} {@code ICourseDelivery}, UC12).
 *
 * @author Hieu
 */
public interface ICourseDelivery {

	RequirementReceptionResponse receiveRequirement(Long requirementId, Long lecturerUserId,
			ReceiveRequirementRequest request);

	void cancelReception(Long requirementId, Long lecturerUserId);

	List<RequirementReceptionResponse> listReceivedRequirements(Long lecturerUserId);
}
