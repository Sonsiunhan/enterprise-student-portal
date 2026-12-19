package com.ooad.portal.domain.systemmonitoring;

import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Operational or security incident tracked separately from immutable
 * {@link AuditLog} records (UC07).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "incident_records")
public class IncidentRecord extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "title", nullable = false, length = 255)
	private String title;

	@Column(name = "description", nullable = false, columnDefinition = "TEXT")
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(name = "severity", nullable = false, length = 30)
	private IncidentSeverity severity;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 30)
	private IncidentStatus status;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "audit_log_id")
	private AuditLog auditLog;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assigned_to")
	private User assignedTo;

	@Column(name = "resolution_note", columnDefinition = "TEXT")
	private String resolutionNote;

	@Column(name = "resolved_at")
	private Instant resolvedAt;

	protected IncidentRecord() {
	}

	public IncidentRecord(String title, String description, IncidentSeverity severity, AuditLog auditLog,
			User assignedTo) {
		this.title = title;
		this.description = description;
		this.severity = severity;
		this.status = IncidentStatus.OPEN;
		this.auditLog = auditLog;
		this.assignedTo = assignedTo;
	}

	public Long getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public IncidentSeverity getSeverity() {
		return severity;
	}

	public IncidentStatus getStatus() {
		return status;
	}

	public AuditLog getAuditLog() {
		return auditLog;
	}

	public User getAssignedTo() {
		return assignedTo;
	}

	public String getResolutionNote() {
		return resolutionNote;
	}

	public Instant getResolvedAt() {
		return resolvedAt;
	}

	/**
	 * Updates incident resolution status and records resolution timestamp when
	 * resolved or closed.
	 *
	 * @author @Sonsiunhan
	 */
	public void updateStatus(IncidentStatus newStatus, String resolutionNote, Instant now) {
		this.status = newStatus;
		this.resolutionNote = resolutionNote;
		if (newStatus == IncidentStatus.RESOLVED || newStatus == IncidentStatus.CLOSED) {
			this.resolvedAt = now;
		}
	}
}
