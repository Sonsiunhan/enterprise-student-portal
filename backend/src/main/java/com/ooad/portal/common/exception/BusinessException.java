package com.ooad.portal.common.exception;

import java.util.Objects;

/**
 * Domain exception carrying a structured {@link ErrorCode} for business rule
 * violations.
 *
 * @author @Sonsiunhan
 */
public class BusinessException extends RuntimeException {

	private final ErrorCode errorCode;

	public BusinessException(ErrorCode errorCode) {
		super(Objects.requireNonNull(errorCode, "errorCode must not be null").getDefaultMessage());
		this.errorCode = errorCode;
	}

	public BusinessException(ErrorCode errorCode, String message) {
		super(message);
		this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
	}

	public BusinessException(ErrorCode errorCode, String message, Throwable cause) {
		super(message, cause);
		this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
	}

	public ErrorCode getErrorCode() {
		return errorCode;
	}
}
