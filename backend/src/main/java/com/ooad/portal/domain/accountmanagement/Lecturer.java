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
 * Lecturer profile linked 1-to-1 with {@link User} via shared primary key.
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "lecturers")
public class Lecturer extends BaseEntity {

	@Id
	@Column(name = "user_id")
	private Long userId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private User user;

	@Column(name = "lecturer_code", nullable = false, unique = true, length = 50)
	private String lecturerCode;

	@Column(name = "department", length = 150)
	private String department;

	@Column(name = "academic_title", length = 100)
	private String academicTitle;

	protected Lecturer() {
	}

	public Lecturer(User user, String lecturerCode, String department, String academicTitle) {
		this.user = user;
		this.lecturerCode = lecturerCode;
		this.department = department;
		this.academicTitle = academicTitle;
	}

	public Long getUserId() {
		return userId;
	}

	public User getUser() {
		return user;
	}

	public String getLecturerCode() {
		return lecturerCode;
	}

	public String getDepartment() {
		return department;
	}

	public String getAcademicTitle() {
		return academicTitle;
	}

	public void updateDetails(String department, String academicTitle) {
		this.department = department;
		this.academicTitle = academicTitle;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Lecturer other)) {
			return false;
		}
		return lecturerCode != null && Objects.equals(lecturerCode, other.lecturerCode);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(lecturerCode);
	}
}
