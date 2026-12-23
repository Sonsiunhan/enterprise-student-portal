package com.ooad.portal.services.academicintegration;

import com.ooad.portal.services.academicintegration.dto.response.SyncResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Persistent synchronization history record replacing in-memory history so
 * multi-replica deployments and restarts preserve sync outcomes ([10] §2.5).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "academic_sync_history")
public class AcademicSyncHistoryRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "job_id", nullable = false, unique = true, length = 100)
	private String jobId;

	@Column(name = "semester", nullable = false, length = 50)
	private String semester;

	@Column(name = "snapshot_id", nullable = false, length = 100)
	private String snapshotId;

	@Column(name = "synced_at", nullable = false)
	private Instant syncedAt;

	@Column(name = "lecturers_created", nullable = false)
	private int lecturersCreated;

	@Column(name = "lecturers_updated", nullable = false)
	private int lecturersUpdated;

	@Column(name = "students_created", nullable = false)
	private int studentsCreated;

	@Column(name = "students_updated", nullable = false)
	private int studentsUpdated;

	@Column(name = "classes_created", nullable = false)
	private int classesCreated;

	@Column(name = "classes_updated", nullable = false)
	private int classesUpdated;

	@Column(name = "enrollments_added", nullable = false)
	private int enrollmentsAdded;

	@Column(name = "status", nullable = false, length = 40)
	private String status;

	protected AcademicSyncHistoryRecord() {
	}

	public AcademicSyncHistoryRecord(String jobId, SyncResult result) {
		this.jobId = jobId;
		this.semester = result.semester();
		this.snapshotId = result.snapshotId();
		this.syncedAt = result.syncedAt();
		this.lecturersCreated = result.lecturersCreated();
		this.lecturersUpdated = result.lecturersUpdated();
		this.studentsCreated = result.studentsCreated();
		this.studentsUpdated = result.studentsUpdated();
		this.classesCreated = result.classesCreated();
		this.classesUpdated = result.classesUpdated();
		this.enrollmentsAdded = result.enrollmentsAdded();
		this.status = result.status();
	}

	public SyncResult toSyncResult() {
		return new SyncResult(semester, snapshotId, syncedAt, lecturersCreated, lecturersUpdated, studentsCreated,
				studentsUpdated, classesCreated, classesUpdated, enrollmentsAdded, status);
	}
}
