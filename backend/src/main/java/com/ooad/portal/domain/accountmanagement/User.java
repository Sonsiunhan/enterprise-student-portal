package com.ooad.portal.domain.accountmanagement;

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
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Core user account entity managing authentication state, lockout policy, and
 * role assignment.
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "users")
public class User extends BaseEntity {

	public static final int MAX_FAILED_LOGIN_ATTEMPTS = 5;
	public static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "email", nullable = false, unique = true, length = 255)
	private String email;

	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Column(name = "full_name", nullable = false, length = 150)
	private String fullName;

	@Column(name = "phone", length = 30)
	private String phone;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 40)
	private AccountStatus status;

	@Column(name = "failed_login_attempts", nullable = false)
	private int failedLoginAttempts;

	@Column(name = "locked_until")
	private Instant lockedUntil;

	@Column(name = "last_activity_at")
	private Instant lastActivityAt;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "role_id", nullable = false)
	private Role role;

	@Version
	@Column(name = "version", nullable = false)
	private long version;

	protected User() {
	}

	public User(String email, String passwordHash, String fullName, String phone, AccountStatus status, Role role) {
		this.email = email;
		this.passwordHash = passwordHash;
		this.fullName = fullName;
		this.phone = phone;
		this.status = status;
		this.role = role;
		this.failedLoginAttempts = 0;
	}

	public Long getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public String getFullName() {
		return fullName;
	}

	public String getPhone() {
		return phone;
	}

	public AccountStatus getStatus() {
		return status;
	}

	public int getFailedLoginAttempts() {
		return failedLoginAttempts;
	}

	public Instant getLockedUntil() {
		return lockedUntil;
	}

	public Instant getLastActivityAt() {
		return lastActivityAt;
	}

	public Role getRole() {
		return role;
	}

	public void updateProfile(String fullName, String phone) {
		this.fullName = fullName;
		this.phone = phone;
	}

	public void changePasswordHash(String newPasswordHash) {
		this.passwordHash = newPasswordHash;
	}

	public void changeStatus(AccountStatus newStatus) {
		this.status = newStatus;
	}

	public void changeRole(Role newRole) {
		this.role = newRole;
	}

	public void touchActivity(Instant now) {
		this.lastActivityAt = now;
	}

	/**
	 * Checks whether the account is permanently locked or currently within its
	 * temporary 15-minute lockout window.
	 *
	 * @author @Sonsiunhan
	 */
	public boolean isLocked(Instant now) {
		if (status == AccountStatus.LOCKED) {
			return true;
		}
		return lockedUntil != null && lockedUntil.isAfter(now);
	}

	/**
	 * Increments consecutive failed login attempts and activates a 15-minute
	 * temporary lockout on the 5th failure (UC01 / P1-04).
	 *
	 * @author @Sonsiunhan
	 */
	public void recordFailedLogin(Instant now) {
		this.failedLoginAttempts += 1;
		if (this.failedLoginAttempts >= MAX_FAILED_LOGIN_ATTEMPTS) {
			this.lockedUntil = now.plus(LOCKOUT_DURATION);
		}
	}

	public void resetFailedLogins(Instant now) {
		this.failedLoginAttempts = 0;
		this.lockedUntil = null;
		this.lastActivityAt = now;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof User other)) {
			return false;
		}
		return email != null && Objects.equals(email, other.email);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(email);
	}

	@Override
	public String toString() {
		return "User{id=" + id + ", email='" + email + "', status=" + status + "}";
	}
}
