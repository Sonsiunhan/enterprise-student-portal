package com.ooad.portal.persistence.repository.classandgroup;

import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for class-specific {@link AssignmentMilestone}
 * records.
 *
 * @author @Sonsiunhan
 */
public interface AssignmentMilestoneRepository extends JpaRepository<AssignmentMilestone, Long> {

	List<AssignmentMilestone> findByAssignmentIdOrderByOrderIndexAsc(Long assignmentId);

	@EntityGraph(attributePaths = {"assignment", "assignment.courseClass", "assignment.courseClass.lecturer",
			"assignment.courseClass.lecturer.user", "assignment.reception", "assignment.reception.requirement",
			"assignment.reception.requirement.enterprise"})
	Optional<AssignmentMilestone> findWithAssignmentDetailsById(Long id);
}
