package com.ooad.portal.domain.accountmanagement;

import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.Objects;

/**
 * Student profile linked 1-to-1 with {@link User} via shared primary key.
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "students")
public class Student extends BaseEntity {

	@Id
	@Column(name = "user_id")
	private Long userId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private User user;

	@Column(name = "student_code", nullable = false, unique = true, length = 50)
	private String studentCode;

	@Column(name = "major", length = 150)
	private String major;

	@Column(name = "cohort", length = 50)
	private String cohort;

	protected Student() {
	}

	public Student(User user, String studentCode, String major, String cohort) {
		this.user = user;
		this.studentCode = studentCode;
		this.major = major;
		this.cohort = cohort;
	}

	public Long getUserId() {
		return userId;
	}

	public User getUser() {
		return user;
	}

	public String getStudentCode() {
		return studentCode;
	}

	public String getMajor() {
		return major;
	}

	public String getCohort() {
		return cohort;
	}

	public void updateAcademicInfo(String major, String cohort) {
		this.major = major;
		this.cohort = cohort;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Student other)) {
			return false;
		}
		return studentCode != null && Objects.equals(studentCode, other.studentCode);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(studentCode);
	}
}
