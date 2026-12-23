package com.ooad.portal.common.exception;

import com.ooad.portal.common.audit.AuditEventCommand;
import com.ooad.portal.common.audit.AuditEventPublisher;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.dto.FieldErrorDetail;
import com.ooad.portal.common.security.PortalUserPrincipal;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Global REST exception handler converting domain, validation, concurrency, and
 * unexpected errors into unified {@link ApiResponse} payloads without exposing
 * internal stack traces, while forwarding security and critical system errors
 * to {@link AuditEventPublisher} ([8] §2.3.5, [9] §2.1.3 & §2.5.3).
 *
 * @author @Sonsiunhan
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final ObjectProvider<AuditEventPublisher> auditEventPublisherProvider;

	@Autowired
	public GlobalExceptionHandler(ObjectProvider<AuditEventPublisher> auditEventPublisherProvider) {
		this.auditEventPublisherProvider = auditEventPublisherProvider;
	}

	public GlobalExceptionHandler() {
		this.auditEventPublisherProvider = null;
	}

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

	/**
	 * Translates optimistic locking version conflicts into HTTP 409 Conflict ([9]
	 * §2.1.3, §2.5.3).
	 *
	 * @author @Sonsiunhan
	 */
	@ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockException.class})
	public ResponseEntity<ApiResponse<Void>> handleOptimisticLockConflict(Exception ex) {
		log.warn("Optimistic locking conflict detected: {}", ex.getMessage());
		ErrorCode errorCode = ErrorCode.CONFLICT;
		return ResponseEntity.status(errorCode.getHttpStatus()).body(
				ApiResponse.error(errorCode.getCode(), "Dữ liệu vừa được cập nhật bởi phiên khác. Vui lòng tải lại"));
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
		recordAudit("ACCESS_DENIED", "SECURITY", 403, "DENIED", request, ex.getMessage());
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
	 * Fallback handler logging unexpected errors server-side, recording a critical
	 * audit trail entry, and returning a safe generic response ([8] §2.3.5.2).
	 *
	 * @author @Sonsiunhan
	 */
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception occurred", ex);
		recordAudit("SYSTEM_ERROR", "SYSTEM", 500, "ERROR", request, ex.getClass().getSimpleName());
		ErrorCode errorCode = ErrorCode.INTERNAL_ERROR;
		return ResponseEntity.status(errorCode.getHttpStatus())
				.body(ApiResponse.error(errorCode.getCode(), errorCode.getDefaultMessage()));
	}

	private void recordAudit(String action, String resourceType, int status, String businessResult,
			HttpServletRequest request, String detailSuffix) {
		AuditEventPublisher publisher = auditEventPublisherProvider != null
				? auditEventPublisherProvider.getIfAvailable()
				: null;
		if (publisher == null) {
			return;
		}
		Long actorId = resolveActorId();
		String sourceIp = resolveSourceIp(request);
		String uri = request != null ? request.getRequestURI() : "UNKNOWN";
		String method = request != null ? request.getMethod() : "UNKNOWN";
		String details = method + " " + uri + (detailSuffix != null ? " (" + detailSuffix + ")" : "");
		publisher.recordAsync(new AuditEventCommand(Instant.now(), actorId, action, resourceType, null, sourceIp,
				status, businessResult, details));
	}

	private Long resolveActorId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof PortalUserPrincipal principal) {
			return principal.userId();
		}
		return null;
	}

	private String resolveSourceIp(HttpServletRequest request) {
		if (request == null) {
			return "unknown";
		}
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}
}
