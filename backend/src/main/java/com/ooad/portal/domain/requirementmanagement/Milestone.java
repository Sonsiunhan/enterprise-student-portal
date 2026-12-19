package com.ooad.portal.domain.requirementmanagement;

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

/**
 * Template milestone defined by an enterprise on a {@link Requirement} (UC09).
 * Cloned into class-specific {@code AssignmentMilestone} records when assigned
 * to a course class (P1-06).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "milestones")
public class Milestone extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "requirement_id", nullable = false)
	private Requirement requirement;

	@Column(name = "title", nullable = false, length = 255)
	private String title;

	@Column(name = "deliverable_description", columnDefinition = "TEXT")
	private String deliverableDescription;

	@Column(name = "order_index", nullable = false)
	private int orderIndex;

	@Column(name = "due_offset_days", nullable = false)
	private int dueOffsetDays;

	protected Milestone() {
	}

	public Milestone(Requirement requirement, String title, String deliverableDescription, int orderIndex,
			int dueOffsetDays) {
		this.requirement = requirement;
		this.title = title;
		this.deliverableDescription = deliverableDescription;
		this.orderIndex = orderIndex;
		this.dueOffsetDays = dueOffsetDays;
	}

	public Long getId() {
		return id;
	}

	public Requirement getRequirement() {
		return requirement;
	}

	public String getTitle() {
		return title;
	}

	public String getDeliverableDescription() {
		return deliverableDescription;
	}

	public int getOrderIndex() {
		return orderIndex;
	}

	public int getDueOffsetDays() {
		return dueOffsetDays;
	}

	public void updateDetails(String title, String deliverableDescription, int orderIndex, int dueOffsetDays) {
		this.title = title;
		this.deliverableDescription = deliverableDescription;
		this.orderIndex = orderIndex;
		this.dueOffsetDays = dueOffsetDays;
	}
}
