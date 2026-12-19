package com.ooad.portal.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

/**
 * Unified REST API response envelope for both success and error payloads.
 *
 * @param <T>
 *            response payload type
 * @author @Sonsiunhan
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, String code, String message, T data, List<FieldErrorDetail> errors,
		Instant timestamp) {

	private static final String DEFAULT_OK_CODE = "OK";
	private static final String DEFAULT_OK_MESSAGE = "Thành công";

	public ApiResponse {
		errors = errors == null ? null : List.copyOf(errors);
	}

	public static <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(true, DEFAULT_OK_CODE, DEFAULT_OK_MESSAGE, data, null, Instant.now());
	}

	public static <T> ApiResponse<T> ok(String message, T data) {
		return new ApiResponse<>(true, DEFAULT_OK_CODE, message, data, null, Instant.now());
	}

	public static <T> ApiResponse<T> error(String code, String message) {
		return new ApiResponse<>(false, code, message, null, null, Instant.now());
	}

	public static <T> ApiResponse<T> validationError(String code, String message, List<FieldErrorDetail> errors) {
		List<FieldErrorDetail> safeErrors = errors == null ? List.of() : List.copyOf(errors);
		return new ApiResponse<>(false, code, message, null, safeErrors, Instant.now());
	}
}
