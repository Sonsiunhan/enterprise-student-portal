package com.ooad.portal.domain.evaluation;

import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Academic grade recorded by a {@link Lecturer} for a {@link Submission}
 * (UC14). Students only see evaluations once {@code published} is {@code true}
 * (UC18, P1-10).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "academic_evaluations")
public class AcademicEvaluation extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "submission_id", nullable = false, unique = true)
	private Submission submission;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "lecturer_id", nullable = false)
	private Lecturer lecturer;

	@Column(name = "score", nullable = false, precision = 4, scale = 2)
	private BigDecimal score;

	@Column(name = "comment", columnDefinition = "TEXT")
	private String comment;

	@Column(name = "published", nullable = false)
	private boolean published;

	@Column(name = "published_at")
	private Instant publishedAt;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	protected AcademicEvaluation() {
	}

	public AcademicEvaluation(Submission submission, Lecturer lecturer, BigDecimal score, String comment) {
		this.submission = submission;
		this.lecturer = lecturer;
		this.score = score;
		this.comment = comment;
		this.published = false;
	}

	public Long getId() {
		return id;
	}

	public Submission getSubmission() {
		return submission;
	}

	public Lecturer getLecturer() {
		return lecturer;
	}

	public BigDecimal getScore() {
		return score;
	}

	public String getComment() {
		return comment;
	}

	public boolean isPublished() {
		return published;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public void updateDraft(BigDecimal score, String comment) {
		this.score = score;
		this.comment = comment;
	}

	public void publish(Instant publishedAt) {
		this.published = true;
		this.publishedAt = publishedAt;
	}
}
