package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for class-specific {@link AssignmentMilestone}
 * records.
 *
 * @author @Sonsiunhan
 */
public interface AssignmentMilestoneRepository extends JpaRepository<AssignmentMilestone, Long> {

	List<AssignmentMilestone> findByAssignmentIdOrderByOrderIndexAsc(Long assignmentId);
}
