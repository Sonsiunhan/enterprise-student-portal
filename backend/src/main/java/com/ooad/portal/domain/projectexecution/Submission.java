package com.ooad.portal.domain.projectexecution;

import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.persistence.BaseEntity;
import com.ooad.portal.services.filestorage.FileMetadata;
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
 * Versioned deliverable submitted by a {@link StudentGroup} for an
 * {@link AssignmentMilestone}, with optional idempotency key to prevent
 * duplicate retries (UC17, [9] §2.4).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "submissions", uniqueConstraints = @UniqueConstraint(name = "uq_submission_group_milestone_version", columnNames = {
		"group_id", "assignment_milestone_id", "version_number"}))
public class Submission extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id", nullable = false)
	private StudentGroup group;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "assignment_milestone_id", nullable = false)
	private AssignmentMilestone assignmentMilestone;

	@Column(name = "version_number", nullable = false)
	private int versionNumber;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "file_id", nullable = false)
	private FileMetadata file;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "submitted_by_id", nullable = false)
	private Student submittedBy;

	@Column(name = "note", columnDefinition = "TEXT")
	private String note;

	@Column(name = "idempotency_key", unique = true, length = 100)
	private String idempotencyKey;

	@Column(name = "submitted_at", nullable = false)
	private Instant submittedAt;

	protected Submission() {
	}

	public Submission(StudentGroup group, AssignmentMilestone assignmentMilestone, int versionNumber, FileMetadata file,
			Student submittedBy, String note, String idempotencyKey, Instant submittedAt) {
		this.group = group;
		this.assignmentMilestone = assignmentMilestone;
		this.versionNumber = versionNumber;
		this.file = file;
		this.submittedBy = submittedBy;
		this.note = note;
		this.idempotencyKey = idempotencyKey;
		this.submittedAt = submittedAt;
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

	public int getVersionNumber() {
		return versionNumber;
	}

	public FileMetadata getFile() {
		return file;
	}

	public Student getSubmittedBy() {
		return submittedBy;
	}

	public String getNote() {
		return note;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public Instant getSubmittedAt() {
		return submittedAt;
	}
}
