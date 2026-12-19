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

/**
 * Student project group formed within an {@link Assignment}, supporting leader
 * transfer and disbanding rules (UC16, P1-07).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "student_groups")
public class StudentGroup extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "assignment_id", nullable = false)
	private Assignment assignment;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "leader_id", nullable = false)
	private Student leader;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 40)
	private GroupStatus status;

	protected StudentGroup() {
	}

	public StudentGroup(Assignment assignment, String name, Student leader) {
		this.assignment = assignment;
		this.name = name;
		this.leader = leader;
		this.status = GroupStatus.ACTIVE;
	}

	public Long getId() {
		return id;
	}

	public Assignment getAssignment() {
		return assignment;
	}

	public String getName() {
		return name;
	}

	public Student getLeader() {
		return leader;
	}

	public GroupStatus getStatus() {
		return status;
	}

	public void transferLeadership(Student newLeader) {
		this.leader = newLeader;
	}

	public void disband() {
		this.status = GroupStatus.DISBANDED;
	}
}
