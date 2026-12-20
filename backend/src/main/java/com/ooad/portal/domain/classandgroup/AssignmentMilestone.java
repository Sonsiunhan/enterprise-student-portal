package com.ooad.portal.domain.classandgroup;

import com.ooad.portal.domain.requirementmanagement.Milestone;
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
import java.time.Instant;

/**
 * Class-specific milestone cloned from a template {@link Milestone} when a
 * lecturer assigns a requirement to a class, enabling independent deadline
 * adjustments and extensions per class (UC13, UC14, P1-06).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "assignment_milestones")
public class AssignmentMilestone extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "assignment_id", nullable = false)
	private Assignment assignment;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "source_milestone_id")
	private Milestone sourceMilestone;

	@Column(name = "title", nullable = false, length = 255)
	private String title;

	@Column(name = "deliverable_description", columnDefinition = "TEXT")
	private String deliverableDescription;

	@Column(name = "order_index", nullable = false)
	private int orderIndex;

	@Column(name = "due_at", nullable = false)
	private Instant dueAt;

	@Column(name = "max_submissions", nullable = false)
	private int maxSubmissions;

	protected AssignmentMilestone() {
	}

	public AssignmentMilestone(Assignment assignment, Milestone sourceMilestone, String title,
			String deliverableDescription, int orderIndex, Instant dueAt, int maxSubmissions) {
		this.assignment = assignment;
		this.sourceMilestone = sourceMilestone;
		this.title = title;
		this.deliverableDescription = deliverableDescription;
		this.orderIndex = orderIndex;
		this.dueAt = dueAt;
		this.maxSubmissions = maxSubmissions;
	}

	public Long getId() {
		return id;
	}

	public Assignment getAssignment() {
		return assignment;
	}

	public Milestone getSourceMilestone() {
		return sourceMilestone;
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

	public Instant getDueAt() {
		return dueAt;
	}

	public int getMaxSubmissions() {
		return maxSubmissions;
	}

	public void updateDetails(String title, String deliverableDescription, int orderIndex, Instant dueAt,
			int maxSubmissions) {
		this.title = title;
		this.deliverableDescription = deliverableDescription;
		this.orderIndex = orderIndex;
		this.dueAt = dueAt;
		this.maxSubmissions = maxSubmissions;
	}

	public void extendDeadline(Instant newDueAt) {
		this.dueAt = newDueAt;
	}
}
