package com.ooad.portal.application.courseprojectdelivery.dto.response;

public record EnterpriseSubmissionResponse(String groupName, SubmissionResponse submission,
		AcceptanceResponse acceptance) {
}
