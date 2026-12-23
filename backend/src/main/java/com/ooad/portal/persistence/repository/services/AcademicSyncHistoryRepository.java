package com.ooad.portal.persistence.repository.services;

import com.ooad.portal.services.academicintegration.AcademicSyncHistoryRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for academic synchronization history summaries ([10]
 * §2.5).
 *
 * @author @Sonsiunhan
 */
public interface AcademicSyncHistoryRepository extends JpaRepository<AcademicSyncHistoryRecord, Long> {

	List<AcademicSyncHistoryRecord> findTop50ByOrderBySyncedAtDesc();
}
