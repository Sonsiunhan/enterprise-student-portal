package com.ooad.portal.domain.classandgroup;

import com.ooad.portal.domain.requirementmanagement.RequirementReception;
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

/**
 * Project assignment issued by a lecturer to a {@link CourseClass} from an
 * adopted {@link RequirementReception} (UC13).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "assignments")
public class Assignment extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "course_class_id", nullable = false)
	private CourseClass courseClass;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reception_id", nullable = false)
	private RequirementReception reception;

	@Column(name = "title", nullable = false, length = 255)
	private String title;

	@Column(name = "instructions", columnDefinition = "TEXT")
	private String instructions;

	@Column(name = "min_group_size", nullable = false)
	private int minGroupSize;

	@Column(name = "max_group_size", nullable = false)
	private int maxGroupSize;

	@Column(name = "max_submissions_per_milestone", nullable = false)
	private int maxSubmissionsPerMilestone;

	@Column(name = "group_locked", nullable = false)
	private boolean groupLocked;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 40)
	private AssignmentStatus status;

	protected Assignment() {
	}

	public Assignment(CourseClass courseClass, RequirementReception reception, String title, String instructions,
			int minGroupSize, int maxGroupSize, int maxSubmissionsPerMilestone) {
		this.courseClass = courseClass;
		this.reception = reception;
		this.title = title;
		this.instructions = instructions;
		this.minGroupSize = minGroupSize;
		this.maxGroupSize = maxGroupSize;
		this.maxSubmissionsPerMilestone = maxSubmissionsPerMilestone;
		this.groupLocked = false;
		this.status = AssignmentStatus.ACTIVE;
	}

	public Long getId() {
		return id;
	}

	public CourseClass getCourseClass() {
		return courseClass;
	}

	public RequirementReception getReception() {
		return reception;
	}

	public String getTitle() {
		return title;
	}

	public String getInstructions() {
		return instructions;
	}

	public int getMinGroupSize() {
		return minGroupSize;
	}

	public int getMaxGroupSize() {
		return maxGroupSize;
	}

	public int getMaxSubmissionsPerMilestone() {
		return maxSubmissionsPerMilestone;
	}

	public boolean isGroupLocked() {
		return groupLocked;
	}

	public AssignmentStatus getStatus() {
		return status;
	}

	public void updateDetails(String title, String instructions, int minGroupSize, int maxGroupSize,
			int maxSubmissionsPerMilestone) {
		this.title = title;
		this.instructions = instructions;
		this.minGroupSize = minGroupSize;
		this.maxGroupSize = maxGroupSize;
		this.maxSubmissionsPerMilestone = maxSubmissionsPerMilestone;
	}

	public void cancel() {
		this.status = AssignmentStatus.CANCELLED;
	}

	public void lockGroups() {
		this.groupLocked = true;
	}
}
