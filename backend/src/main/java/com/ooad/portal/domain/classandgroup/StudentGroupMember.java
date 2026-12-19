package com.ooad.portal.domain.classandgroup;

import com.ooad.portal.domain.accountmanagement.Student;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Membership link between a {@link StudentGroup} and a {@link Student}.
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "student_group_members")
public class StudentGroupMember {

	@EmbeddedId
	private StudentGroupMemberId id;

	@MapsId("groupId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id")
	private StudentGroup group;

	@MapsId("studentId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "student_id")
	private Student student;

	@Column(name = "joined_at", nullable = false)
	private Instant joinedAt;

	protected StudentGroupMember() {
	}

	public StudentGroupMember(StudentGroup group, Student student, Instant joinedAt) {
		this.id = new StudentGroupMemberId(group.getId(), student.getUserId());
		this.group = group;
		this.student = student;
		this.joinedAt = joinedAt;
	}

	public StudentGroupMemberId getId() {
		return id;
	}

	public StudentGroup getGroup() {
		return group;
	}

	public Student getStudent() {
		return student;
	}

	public Instant getJoinedAt() {
		return joinedAt;
	}
}
