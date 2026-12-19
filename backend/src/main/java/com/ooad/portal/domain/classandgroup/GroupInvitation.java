package com.ooad.portal.domain.classandgroup;

import com.ooad.portal.domain.accountmanagement.Student;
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
 * Expiring invitation sent to a classmate to join a {@link StudentGroup}
 * (UC16).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "group_invitations")
public class GroupInvitation extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id", nullable = false)
	private StudentGroup group;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "invited_student_id", nullable = false)
	private Student invitedStudent;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "invited_by_id", nullable = false)
	private Student invitedBy;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 40)
	private InvitationStatus status;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "responded_at")
	private Instant respondedAt;

	protected GroupInvitation() {
	}

	public GroupInvitation(StudentGroup group, Student invitedStudent, Student invitedBy, Instant expiresAt) {
		this.group = group;
		this.invitedStudent = invitedStudent;
		this.invitedBy = invitedBy;
		this.status = InvitationStatus.INVITATION_PENDING;
		this.expiresAt = expiresAt;
	}

	public Long getId() {
		return id;
	}

	public StudentGroup getGroup() {
		return group;
	}

	public Student getInvitedStudent() {
		return invitedStudent;
	}

	public Student getInvitedBy() {
		return invitedBy;
	}

	public InvitationStatus getStatus() {
		return status;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public Instant getRespondedAt() {
		return respondedAt;
	}

	public void respond(InvitationStatus decision, Instant respondedAt) {
		this.status = decision;
		this.respondedAt = respondedAt;
	}
}
