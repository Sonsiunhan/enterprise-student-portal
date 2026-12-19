package com.ooad.portal.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Centralized application error codes mapped to HTTP statuses and default
 * Vietnamese messages.
 *
 * @author @Sonsiunhan
 */
public enum ErrorCode {

	BAD_REQUEST(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Yêu cầu không hợp lệ"), VALIDATION_ERROR(HttpStatus.BAD_REQUEST,
			"VALIDATION_ERROR", "Dữ liệu đầu vào chưa hợp lệ"), UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
					"Vui lòng đăng nhập để tiếp tục"), FORBIDDEN(HttpStatus.FORBIDDEN, "FORBIDDEN",
							"Bạn không có quyền thực hiện thao tác này"), ACCOUNT_LOCKED(HttpStatus.LOCKED,
									"ACCOUNT_LOCKED", "Tài khoản tạm thời bị khóa"), NOT_FOUND(HttpStatus.NOT_FOUND,
											"NOT_FOUND",
											"Không tìm thấy dữ liệu yêu cầu"), CONFLICT(HttpStatus.CONFLICT, "CONFLICT",
													"Dữ liệu bị trùng lặp hoặc xung đột trạng thái"), PAYLOAD_TOO_LARGE(
															HttpStatus.PAYLOAD_TOO_LARGE, "PAYLOAD_TOO_LARGE",
															"Kích thước tệp vượt quá giới hạn cho phép (tối đa 50 MB)"), INTERNAL_ERROR(
																	HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
																	"Hệ thống đang bận, vui lòng thử lại sau");

	private final HttpStatus httpStatus;
	private final String code;
	private final String defaultMessage;

	ErrorCode(HttpStatus httpStatus, String code, String defaultMessage) {
		this.httpStatus = httpStatus;
		this.code = code;
		this.defaultMessage = defaultMessage;
	}

	public HttpStatus getHttpStatus() {
		return httpStatus;
	}

	public String getCode() {
		return code;
	}

	public String getDefaultMessage() {
		return defaultMessage;
	}
}
