package com.ooad.portal.services.academicintegration;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Distributed per-semester lock row preventing concurrent
 * {@code AcademicSyncWorkerProcess} replicas from synchronizing the same
 * semester simultaneously ([9] §2.8.3, [10] §2.5).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "academic_sync_locks")
public class AcademicSyncLock {

	@Id
	@Column(name = "semester", nullable = false, length = 50)
	private String semester;

	@Column(name = "owner_job_id", nullable = false, length = 100)
	private String ownerJobId;

	@Column(name = "locked_at", nullable = false)
	private Instant lockedAt;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	protected AcademicSyncLock() {
	}

	public AcademicSyncLock(String semester, String ownerJobId, Instant lockedAt, Instant expiresAt) {
		this.semester = semester;
		this.ownerJobId = ownerJobId;
		this.lockedAt = lockedAt;
		this.expiresAt = expiresAt;
	}

	public String getSemester() {
		return semester;
	}

	public String getOwnerJobId() {
		return ownerJobId;
	}

	public Instant getLockedAt() {
		return lockedAt;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}
}
