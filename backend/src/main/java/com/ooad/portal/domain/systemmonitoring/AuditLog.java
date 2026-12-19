package com.ooad.portal.domain.systemmonitoring;

import com.ooad.portal.domain.accountmanagement.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import org.hibernate.annotations.Immutable;

/**
 * Append-only system audit log entry capturing mandatory security and activity
 * fields: timestamp, actor, source IP, HTTP response status, and business
 * result (UC07, UC08, [3] §6.4, P1-09).
 *
 * @author @Sonsiunhan
 */
@Entity
@Immutable
@Table(name = "audit_logs")
public class AuditLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "timestamp", nullable = false, updatable = false)
	private Instant timestamp;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "actor_id", updatable = false)
	private User actor;

	@Column(name = "action", nullable = false, updatable = false, length = 100)
	private String action;

	@Column(name = "resource_type", updatable = false, length = 100)
	private String resourceType;

	@Column(name = "resource_id", updatable = false, length = 100)
	private String resourceId;

	@Column(name = "source_ip", updatable = false, length = 64)
	private String sourceIp;

	@Column(name = "response_status", nullable = false, updatable = false)
	private int responseStatus;

	@Column(name = "business_result", nullable = false, updatable = false, length = 50)
	private String businessResult;

	@Column(name = "details", updatable = false, columnDefinition = "TEXT")
	private String details;

	protected AuditLog() {
	}

	public AuditLog(Instant timestamp, User actor, String action, String resourceType, String resourceId,
			String sourceIp, int responseStatus, String businessResult, String details) {
		this.timestamp = Objects.requireNonNull(timestamp, "timestamp must not be null");
		this.actor = actor;
		this.action = Objects.requireNonNull(action, "action must not be null");
		this.resourceType = resourceType;
		this.resourceId = resourceId;
		this.sourceIp = sourceIp;
		this.responseStatus = responseStatus;
		this.businessResult = Objects.requireNonNull(businessResult, "businessResult must not be null");
		this.details = details;
	}

	public Long getId() {
		return id;
	}

	public Instant getTimestamp() {
		return timestamp;
	}

	public User getActor() {
		return actor;
	}

	public String getAction() {
		return action;
	}

	public String getResourceType() {
		return resourceType;
	}

	public String getResourceId() {
		return resourceId;
	}

	public String getSourceIp() {
		return sourceIp;
	}

	public int getResponseStatus() {
		return responseStatus;
	}

	public String getBusinessResult() {
		return businessResult;
	}

	public String getDetails() {
		return details;
	}
}
