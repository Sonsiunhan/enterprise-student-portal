package com.ooad.portal.domain.requirementmanagement;

import com.ooad.portal.domain.accountmanagement.Lecturer;
import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/**
 * Records a {@link Lecturer} adopting a {@link Requirement} (UC12). Uniqueness
 * is scoped to {@code (requirement_id, lecturer_id)} so multiple lecturers may
 * adopt the same published requirement (P1-05).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "requirement_receptions", uniqueConstraints = @UniqueConstraint(name = "uq_requirement_reception_pair", columnNames = {
		"requirement_id", "lecturer_id"}))
public class RequirementReception extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "requirement_id", nullable = false)
	private Requirement requirement;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "lecturer_id", nullable = false)
	private Lecturer lecturer;

	@Column(name = "received_at", nullable = false)
	private Instant receivedAt;

	@Column(name = "notes", columnDefinition = "TEXT")
	private String notes;

	protected RequirementReception() {
	}

	public RequirementReception(Requirement requirement, Lecturer lecturer, Instant receivedAt, String notes) {
		this.requirement = requirement;
		this.lecturer = lecturer;
		this.receivedAt = receivedAt;
		this.notes = notes;
	}

	public Long getId() {
		return id;
	}

	public Requirement getRequirement() {
		return requirement;
	}

	public Lecturer getLecturer() {
		return lecturer;
	}

	public Instant getReceivedAt() {
		return receivedAt;
	}

	public String getNotes() {
		return notes;
	}
}
