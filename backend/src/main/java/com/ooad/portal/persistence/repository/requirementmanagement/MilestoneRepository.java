package com.ooad.portal.persistence.repository.requirementmanagement;

import com.ooad.portal.domain.requirementmanagement.Milestone;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for enterprise template {@link Milestone} records.
 *
 * @author @Sonsiunhan
 */
public interface MilestoneRepository extends JpaRepository<Milestone, Long> {

	List<Milestone> findByRequirementIdOrderByOrderIndexAsc(Long requirementId);
}
