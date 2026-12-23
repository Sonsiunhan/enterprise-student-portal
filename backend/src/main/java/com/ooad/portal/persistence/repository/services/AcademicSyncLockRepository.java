package com.ooad.portal.persistence.repository.services;

import com.ooad.portal.services.academicintegration.AcademicSyncLock;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for distributed per-semester academic sync locks ([9]
 * §2.8.3, [10] §2.5).
 *
 * @author @Sonsiunhan
 */
public interface AcademicSyncLockRepository extends JpaRepository<AcademicSyncLock, String> {

	@Modifying
	@Query("DELETE FROM AcademicSyncLock l WHERE l.semester = :semester AND l.expiresAt < :now")
	int deleteExpiredLock(@Param("semester") String semester, @Param("now") Instant now);

	@Modifying
	@Query("DELETE FROM AcademicSyncLock l WHERE l.semester = :semester AND l.ownerJobId = :ownerJobId")
	int releaseLock(@Param("semester") String semester, @Param("ownerJobId") String ownerJobId);
}
