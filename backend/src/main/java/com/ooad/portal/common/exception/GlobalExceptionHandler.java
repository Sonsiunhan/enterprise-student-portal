package com.ooad.portal.common.exception;

import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.FieldErrorDetail;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Global REST exception handler converting domain, validation, and unexpected
 * errors into unified {@link ApiResponse} payloads without exposing internal
 * stack traces.
 *
 * @author @Sonsiunhan
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	/**
	 * Translates domain {@link BusinessException} into its mapped HTTP status and
	 * error envelope.
	 *
	 * @author @Sonsiunhan
	 */
	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
		ErrorCode errorCode = ex.getErrorCode();
		String message = ex.getMessage() != null ? ex.getMessage() : errorCode.getDefaultMessage();
		return ResponseEntity.status(errorCode.getHttpStatus()).body(ApiResponse.error(errorCode.getCode(), message));
	}

	/**
	 * Collects bean validation failures from {@code @Valid} request bodies into
	 * field-level details.
	 *
	 * @author @Sonsiunhan
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
		List<FieldErrorDetail> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
				.map(err -> new FieldErrorDetail(err.getField(),
						err.getDefaultMessage() != null ? err.getDefaultMessage() : "Giá trị không hợp lệ"))
				.toList();

		ErrorCode errorCode = ErrorCode.VALIDATION_ERROR;
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiResponse.validationError(errorCode.getCode(), errorCode.getDefaultMessage(), fieldErrors));
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException ex) {
		List<FieldErrorDetail> fieldErrors = ex.getConstraintViolations().stream()
				.map(violation -> new FieldErrorDetail(violation.getPropertyPath().toString(), violation.getMessage()))
				.toList();

		ErrorCode errorCode = ErrorCode.VALIDATION_ERROR;
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiResponse.validationError(errorCode.getCode(), errorCode.getDefaultMessage(), fieldErrors));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		ErrorCode errorCode = ErrorCode.BAD_REQUEST;
		String message = "Tham số '" + ex.getName() + "' không đúng định dạng";
		return ResponseEntity.status(errorCode.getHttpStatus()).body(ApiResponse.error(errorCode.getCode(), message));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiResponse<Void>> handleMessageNotReadable(HttpMessageNotReadableException ex) {
		ErrorCode errorCode = ErrorCode.BAD_REQUEST;
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiResponse.error(errorCode.getCode(), "Dữ liệu JSON không đúng định dạng"));
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiResponse<Void>> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex) {
		ErrorCode errorCode = ErrorCode.PAYLOAD_TOO_LARGE;
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiResponse.error(errorCode.getCode(), errorCode.getDefaultMessage()));
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
		ErrorCode errorCode = ErrorCode.FORBIDDEN;
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiResponse.error(errorCode.getCode(), errorCode.getDefaultMessage()));
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleNoResourceFound(NoResourceFoundException ex) {
		ErrorCode errorCode = ErrorCode.NOT_FOUND;
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiResponse.error(errorCode.getCode(), errorCode.getDefaultMessage()));
	}

	/**
	 * Fallback handler logging unexpected errors server-side and returning a safe
	 * generic response.
	 *
	 * @author @Sonsiunhan
	 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception ex) {
		log.error("Unhandled exception occurred", ex);
		ErrorCode errorCode = ErrorCode.INTERNAL_ERROR;
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiResponse.error(errorCode.getCode(), errorCode.getDefaultMessage()));
	}
}
