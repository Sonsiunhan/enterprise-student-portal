package com.ooad.portal.application.accountmanagement.dto.request;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Administrative request payload for locking or unlocking a user account
 * (UC05).
 *
 * @author Hieu
 */
public record AdminUpdateAccountStatusRequest(
		@NotNull(message = "Trạng thái tài khoản không được để trống") AccountStatus status) {
}
