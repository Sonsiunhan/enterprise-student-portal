package com.ooad.portal.domain.requirementmanagement;

import com.ooad.portal.domain.accountmanagement.Enterprise;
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
 * Project requirement published by an {@link Enterprise} for lecturers to
 * review and adopt (UC09, UC11, UC12).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "requirements")
public class Requirement extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "enterprise_id", nullable = false)
	private Enterprise enterprise;

	@Column(name = "title", nullable = false, length = 255)
	private String title;

	@Column(name = "objective", columnDefinition = "TEXT")
	private String objective;

	@Column(name = "description", nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(name = "domain_tag", length = 100)
	private String domainTag;

	@Column(name = "tech_stack", length = 255)
	private String techStack;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 40)
	private RequirementStatus status;

	@Column(name = "registration_deadline")
	private Instant registrationDeadline;

	@Column(name = "overall_deadline")
	private Instant overallDeadline;

	protected Requirement() {
	}

	public Requirement(Enterprise enterprise, String title, String objective, String description, String domainTag,
			String techStack, RequirementStatus status, Instant registrationDeadline, Instant overallDeadline) {
		this.enterprise = enterprise;
		this.title = title;
		this.objective = objective;
		this.description = description;
		this.domainTag = domainTag;
		this.techStack = techStack;
		this.status = status != null ? status : RequirementStatus.DRAFT;
		this.registrationDeadline = registrationDeadline;
		this.overallDeadline = overallDeadline;
	}

	public Long getId() {
		return id;
	}

	public Enterprise getEnterprise() {
		return enterprise;
	}

	public String getTitle() {
		return title;
	}

	public String getObjective() {
		return objective;
	}

	public String getDescription() {
		return description;
	}

	public String getDomainTag() {
		return domainTag;
	}

	public String getTechStack() {
		return techStack;
	}

	public RequirementStatus getStatus() {
		return status;
	}

	public Instant getRegistrationDeadline() {
		return registrationDeadline;
	}

	public Instant getOverallDeadline() {
		return overallDeadline;
	}

	public void updateContent(String title, String objective, String description, String domainTag, String techStack,
			Instant registrationDeadline, Instant overallDeadline) {
		this.title = title;
		this.objective = objective;
		this.description = description;
		this.domainTag = domainTag;
		this.techStack = techStack;
		this.registrationDeadline = registrationDeadline;
		this.overallDeadline = overallDeadline;
	}

	public void changeStatus(RequirementStatus newStatus) {
		this.status = newStatus;
	}
}
