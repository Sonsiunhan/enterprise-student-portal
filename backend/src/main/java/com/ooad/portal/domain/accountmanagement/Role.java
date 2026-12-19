package com.ooad.portal.domain.accountmanagement;

import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * RBAC role grouping a set of {@link Permission}s (ADMIN, ENTERPRISE, LECTURER,
 * STUDENT).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "roles")
public class Role extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "code", nullable = false, unique = true, length = 50)
	private String code;

	@Column(name = "name", nullable = false, length = 100)
	private String name;

	@Column(name = "description", length = 255)
	private String description;

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "role_permissions", joinColumns = @JoinColumn(name = "role_id"), inverseJoinColumns = @JoinColumn(name = "permission_id"))
	private Set<Permission> permissions = new HashSet<>();

	protected Role() {
	}

	public Role(String code, String name, String description) {
		this.code = code;
		this.name = name;
		this.description = description;
	}

	public Long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Set<Permission> getPermissions() {
		return Collections.unmodifiableSet(permissions);
	}

	/**
	 * Replaces the permission set assigned to this role.
	 *
	 * @author @Sonsiunhan
	 */
	public void replacePermissions(Set<Permission> updatedPermissions) {
		this.permissions.clear();
		if (updatedPermissions != null) {
			this.permissions.addAll(updatedPermissions);
		}
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Role other)) {
			return false;
		}
		return code != null && Objects.equals(code, other.code);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(code);
	}
}
