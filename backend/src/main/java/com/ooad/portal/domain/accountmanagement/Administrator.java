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
 * Administrator profile linked 1-to-1 with {@link User} via shared primary key.
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "administrators")
public class Administrator extends BaseEntity {

	@Id
	@Column(name = "user_id")
	private Long userId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private User user;

	@Column(name = "admin_code", nullable = false, unique = true, length = 50)
	private String adminCode;

	@Column(name = "department", length = 150)
	private String department;

	protected Administrator() {
	}

	public Administrator(User user, String adminCode, String department) {
		this.user = user;
		this.adminCode = adminCode;
		this.department = department;
	}

	public Long getUserId() {
		return userId;
	}

	public User getUser() {
		return user;
	}

	public String getAdminCode() {
		return adminCode;
	}

	public String getDepartment() {
		return department;
	}

	public void updateDepartment(String department) {
		this.department = department;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Administrator other)) {
			return false;
		}
		return adminCode != null && Objects.equals(adminCode, other.adminCode);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(adminCode);
	}
}
