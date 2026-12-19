package com.ooad.portal.domain.accountmanagement;

import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

/**
 * Fine-grained RBAC permission assigned to one or more {@link Role}s.
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "permissions")
public class Permission extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "code", nullable = false, unique = true, length = 100)
	private String code;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	@Column(name = "module", nullable = false, length = 100)
	private String module;

	@Column(name = "description", length = 255)
	private String description;

	protected Permission() {
	}

	public Permission(String code, String name, String module, String description) {
		this.code = code;
		this.name = name;
		this.module = module;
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

	public String getModule() {
		return module;
	}

	public String getDescription() {
		return description;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Permission other)) {
			return false;
		}
		return code != null && Objects.equals(code, other.code);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(code);
	}
}
