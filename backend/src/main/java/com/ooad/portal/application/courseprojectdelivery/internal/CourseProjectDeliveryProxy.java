package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.courseprojectdelivery.ICourseDelivery;
import com.ooad.portal.application.courseprojectdelivery.dto.ReceiveRequirementRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.RequirementReceptionResponse;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Thin package-private Subsystem Proxy (Facade + Delegation) implementing
 * {@link ICourseDelivery} for {@code Application.CourseProjectDelivery} ([7]
 * §2.3, UC12).
 *
 * @author Hieu
 */
@Service
class CourseProjectDeliveryProxy implements ICourseDelivery {

	private final RequirementReceptionService requirementReceptionService;

	CourseProjectDeliveryProxy(RequirementReceptionService requirementReceptionService) {
		this.requirementReceptionService = requirementReceptionService;
	}

	@Override
	public RequirementReceptionResponse receiveRequirement(Long requirementId, Long lecturerUserId,
			ReceiveRequirementRequest request) {
		return requirementReceptionService.receiveRequirement(requirementId, lecturerUserId, request);
	}

	@Override
	public void cancelReception(Long requirementId, Long lecturerUserId) {
		requirementReceptionService.cancelReception(requirementId, lecturerUserId);
	}

	@Override
	public List<RequirementReceptionResponse> listReceivedRequirements(Long lecturerUserId) {
		return requirementReceptionService.listReceivedRequirements(lecturerUserId);
	}
}
