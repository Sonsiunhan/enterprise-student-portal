package com.ooad.portal.persistence.repository.requirementmanagement;

import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Requirement} records.
 *
 * @author @Sonsiunhan
 */
public interface RequirementRepository extends JpaRepository<Requirement, Long> {

	Page<Requirement> findByEnterpriseUserId(Long enterpriseId, Pageable pageable);

	Page<Requirement> findByStatus(RequirementStatus status, Pageable pageable);
}
