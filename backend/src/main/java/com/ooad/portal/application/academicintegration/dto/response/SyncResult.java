package com.ooad.portal.application.academicintegration.dto.response;

import java.time.Instant;

/**
 * Summary outcome returned after atomically synchronizing an academic semester
 * snapshot from the external training system (UC19, [7]).
 *
 * @author @Sonsiunhan
 */
public record SyncResult(String semester, String snapshotId, Instant syncedAt, int lecturersCreated,
		int lecturersUpdated, int studentsCreated, int studentsUpdated, int classesCreated, int classesUpdated,
		int enrollmentsAdded, String status) {
}
