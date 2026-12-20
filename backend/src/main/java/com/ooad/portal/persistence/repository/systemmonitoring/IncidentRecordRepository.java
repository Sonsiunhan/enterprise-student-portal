package com.ooad.portal.persistence.repository.systemmonitoring;

import com.ooad.portal.domain.systemmonitoring.IncidentRecord;
import com.ooad.portal.domain.systemmonitoring.IncidentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Persistence repository for {@link IncidentRecord} tracking.
 *
 * @author @Sonsiunhan
 */
public interface IncidentRecordRepository
		extends
			JpaRepository<IncidentRecord, Long>,
			JpaSpecificationExecutor<IncidentRecord> {

	Page<IncidentRecord> findByStatus(IncidentStatus status, Pageable pageable);
}
