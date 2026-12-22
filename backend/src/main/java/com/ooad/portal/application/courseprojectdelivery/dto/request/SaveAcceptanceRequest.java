package com.ooad.portal.application.courseprojectdelivery.dto.request;

import com.ooad.portal.domain.evaluation.AcceptanceStatus;
import jakarta.validation.constraints.NotNull;

public record SaveAcceptanceRequest(@NotNull AcceptanceStatus status, String feedback) {
}
