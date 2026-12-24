package com.ooad.portal.services.notification.internal.email;

/**
 * Exception raised by {@link EmailGateway} distinguishing retryable transient
 * errors from permanent delivery failures routed directly to DLQ.
 *
 * @author @Sonsiunhan
 */
public class EmailDeliveryException extends RuntimeException {

	private final boolean transientFailure;

	private EmailDeliveryException(String message, Throwable cause, boolean transientFailure) {
		super(message, cause);
		this.transientFailure = transientFailure;
	}

	public static EmailDeliveryException transientError(String message) {
		return new EmailDeliveryException(message, null, true);
	}

	public static EmailDeliveryException transientError(String message, Throwable cause) {
		return new EmailDeliveryException(message, cause, true);
	}

	public static EmailDeliveryException permanentError(String message) {
		return new EmailDeliveryException(message, null, false);
	}

	public static EmailDeliveryException permanentError(String message, Throwable cause) {
		return new EmailDeliveryException(message, cause, false);
	}

	public boolean isTransientFailure() {
		return transientFailure;
	}
}
