package com.ooad.portal.services.notification;

import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Persistent notification record tracking delivery status, retry schedule, and
 * user read state.
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "notifications")
public class NotificationRecord extends BaseEntity {

	private static final int MAX_ERROR_LENGTH = 1000;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "event_id", nullable = false, unique = true, length = 64)
	private String eventId;

	@Column(name = "recipient_user_id", nullable = false)
	private Long recipientUserId;

	@Column(name = "recipient_email", length = 255)
	private String recipientEmail;

	@Enumerated(EnumType.STRING)
	@Column(name = "event_type", nullable = false, length = 64)
	private NotificationEventType eventType;

	@Enumerated(EnumType.STRING)
	@Column(name = "channel", nullable = false, length = 32)
	private NotificationChannel channel;

	@Column(name = "title", nullable = false, length = 255)
	private String title;

	@Column(name = "content", nullable = false, columnDefinition = "TEXT")
	private String content;

	@Column(name = "reference_type", length = 64)
	private String referenceType;

	@Column(name = "reference_id")
	private Long referenceId;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 32)
	private NotificationStatus status;

	@Column(name = "retry_count", nullable = false)
	private int retryCount;

	@Column(name = "next_retry_at")
	private Instant nextRetryAt;

	@Column(name = "last_error", length = MAX_ERROR_LENGTH)
	private String lastError;

	@Column(name = "is_read", nullable = false)
	private boolean read;

	@Column(name = "read_at")
	private Instant readAt;

	@Column(name = "sent_at")
	private Instant sentAt;

	protected NotificationRecord() {
	}

	public NotificationRecord(String eventId, Long recipientUserId, String recipientEmail,
			NotificationEventType eventType, NotificationChannel channel, String title, String content,
			String referenceType, Long referenceId) {
		this.eventId = eventId;
		this.recipientUserId = recipientUserId;
		this.recipientEmail = recipientEmail;
		this.eventType = eventType;
		this.channel = channel;
		this.title = title;
		this.content = content;
		this.referenceType = referenceType;
		this.referenceId = referenceId;
		this.status = NotificationStatus.PENDING;
		this.retryCount = 0;
		this.read = false;
	}

	/**
	 * Marks this notification as successfully delivered.
	 *
	 * @author @Sonsiunhan
	 */
	public void markSent(Instant deliveredAt) {
		this.status = NotificationStatus.SENT;
		this.sentAt = deliveredAt;
		this.nextRetryAt = null;
		this.lastError = null;
	}

	/**
	 * Schedules a bounded retry after a transient delivery failure.
	 *
	 * @author @Sonsiunhan
	 */
	public void scheduleRetry(int attemptCount, Instant retryAt, String errorMessage) {
		this.status = NotificationStatus.RETRYING;
		this.retryCount = attemptCount;
		this.nextRetryAt = retryAt;
		this.lastError = truncateError(errorMessage);
	}

	/**
	 * Marks this notification as dead-lettered after permanent failure or exhausted
	 * retries.
	 *
	 * @author @Sonsiunhan
	 */
	public void markDeadLetter(int attemptCount, String errorMessage) {
		this.status = NotificationStatus.DEAD_LETTER;
		this.retryCount = attemptCount;
		this.nextRetryAt = null;
		this.lastError = truncateError(errorMessage);
	}

	/**
	 * Marks this notification as read by its recipient.
	 *
	 * @author @Sonsiunhan
	 */
	public void markAsRead(Instant timestamp) {
		if (!this.read) {
			this.read = true;
			this.readAt = timestamp;
		}
	}

	public NotificationEvent toEvent() {
		return new NotificationEvent(eventId, recipientUserId, recipientEmail, eventType, channel, title, content,
				referenceType, referenceId, retryCount, getCreatedAt() != null ? getCreatedAt() : Instant.now());
	}

	private String truncateError(String errorMessage) {
		if (errorMessage == null) {
			return null;
		}
		return errorMessage.length() <= MAX_ERROR_LENGTH ? errorMessage : errorMessage.substring(0, MAX_ERROR_LENGTH);
	}

	public Long getId() {
		return id;
	}

	public String getEventId() {
		return eventId;
	}

	public Long getRecipientUserId() {
		return recipientUserId;
	}

	public String getRecipientEmail() {
		return recipientEmail;
	}

	public NotificationEventType getEventType() {
		return eventType;
	}

	public NotificationChannel getChannel() {
		return channel;
	}

	public String getTitle() {
		return title;
	}

	public String getContent() {
		return content;
	}

	public String getReferenceType() {
		return referenceType;
	}

	public Long getReferenceId() {
		return referenceId;
	}

	public NotificationStatus getStatus() {
		return status;
	}

	public int getRetryCount() {
		return retryCount;
	}

	public Instant getNextRetryAt() {
		return nextRetryAt;
	}

	public String getLastError() {
		return lastError;
	}

	public boolean isRead() {
		return read;
	}

	public Instant getReadAt() {
		return readAt;
	}

	public Instant getSentAt() {
		return sentAt;
	}
}
