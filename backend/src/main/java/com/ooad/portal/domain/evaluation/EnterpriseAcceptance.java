package com.ooad.portal.domain.evaluation;

import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.projectexecution.Submission;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/**
 * Practical acceptance decision and feedback recorded by an {@link Enterprise}
 * for a {@link Submission} (UC10, UC18).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "enterprise_acceptances")
public class EnterpriseAcceptance extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "submission_id", nullable = false, unique = true)
	private Submission submission;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "enterprise_id", nullable = false)
	private Enterprise enterprise;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 40)
	private AcceptanceStatus status;

	@Column(name = "feedback", columnDefinition = "TEXT")
	private String feedback;

	@Column(name = "evaluated_at", nullable = false)
	private Instant evaluatedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	protected EnterpriseAcceptance() {
	}

	public EnterpriseAcceptance(Submission submission, Enterprise enterprise, AcceptanceStatus status, String feedback,
			Instant evaluatedAt) {
		this.submission = submission;
		this.enterprise = enterprise;
		this.status = status;
		this.feedback = feedback;
		this.evaluatedAt = evaluatedAt;
	}

	public Long getId() {
		return id;
	}

	public Submission getSubmission() {
		return submission;
	}

	public Enterprise getEnterprise() {
		return enterprise;
	}

	public AcceptanceStatus getStatus() {
		return status;
	}

	public String getFeedback() {
		return feedback;
	}

	public Instant getEvaluatedAt() {
		return evaluatedAt;
	}

	public void updateAcceptance(AcceptanceStatus status, String feedback, Instant evaluatedAt) {
		this.status = status;
		this.feedback = feedback;
		this.evaluatedAt = evaluatedAt;
	}
}
