package com.ooad.portal.domain.classandgroup;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

/**
 * Composite primary key for {@link StudentGroupMember}.
 *
 * @author @Sonsiunhan
 */
@Embeddable
public class StudentGroupMemberId implements Serializable {

	@Column(name = "group_id")
	private Long groupId;

	@Column(name = "student_id")
	private Long studentId;

	protected StudentGroupMemberId() {
	}

	public StudentGroupMemberId(Long groupId, Long studentId) {
		this.groupId = groupId;
		this.studentId = studentId;
	}

	public Long getGroupId() {
		return groupId;
	}

	public Long getStudentId() {
		return studentId;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof StudentGroupMemberId other)) {
			return false;
		}
		return Objects.equals(groupId, other.groupId) && Objects.equals(studentId, other.studentId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(groupId, studentId);
	}
}
