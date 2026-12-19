package com.ooad.portal.domain.projectexecution;

import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.StudentGroup;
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
import jakarta.persistence.UniqueConstraint;

/**
 * Tracks a {@link StudentGroup}'s percentage completion and notes for a
 * class-specific {@link AssignmentMilestone} (UC17).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "milestone_progress", uniqueConstraints = @UniqueConstraint(name = "uq_milestone_progress_group_milestone", columnNames = {
		"group_id", "assignment_milestone_id"}))
public class MilestoneProgress extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id", nullable = false)
	private StudentGroup group;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "assignment_milestone_id", nullable = false)
	private AssignmentMilestone assignmentMilestone;

	@Column(name = "progress_percent", nullable = false)
	private int progressPercent;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 40)
	private ProgressStatus status;

	@Column(name = "note", columnDefinition = "TEXT")
	private String note;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "updated_by_id")
	private Student updatedBy;

	protected MilestoneProgress() {
	}

	public MilestoneProgress(StudentGroup group, AssignmentMilestone assignmentMilestone, int progressPercent,
			ProgressStatus status, String note, Student updatedBy) {
		this.group = group;
		this.assignmentMilestone = assignmentMilestone;
		this.progressPercent = progressPercent;
		this.status = status != null ? status : ProgressStatus.IN_PROGRESS;
		this.note = note;
		this.updatedBy = updatedBy;
	}

	public Long getId() {
		return id;
	}

	public StudentGroup getGroup() {
		return group;
	}

	public AssignmentMilestone getAssignmentMilestone() {
		return assignmentMilestone;
	}

	public int getProgressPercent() {
		return progressPercent;
	}

	public ProgressStatus getStatus() {
		return status;
	}

	public String getNote() {
		return note;
	}

	public Student getUpdatedBy() {
		return updatedBy;
	}

	public void updateProgress(int progressPercent, ProgressStatus status, String note, Student updatedBy) {
		this.progressPercent = progressPercent;
		this.status = status;
		this.note = note;
		this.updatedBy = updatedBy;
	}
}
