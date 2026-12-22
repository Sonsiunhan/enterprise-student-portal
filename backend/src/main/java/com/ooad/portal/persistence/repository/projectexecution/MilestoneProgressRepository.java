package com.ooad.portal.persistence.repository.projectexecution;

import com.ooad.portal.domain.projectexecution.MilestoneProgress;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link MilestoneProgress} records.
 *
 * @author @Sonsiunhan
 */
public interface MilestoneProgressRepository extends JpaRepository<MilestoneProgress, Long> {

	List<MilestoneProgress> findByGroupId(Long groupId);

	Optional<MilestoneProgress> findByGroupIdAndAssignmentMilestoneId(Long groupId, Long assignmentMilestoneId);

	@EntityGraph(attributePaths = {"updatedBy", "updatedBy.user"})
	List<MilestoneProgress> findWithUpdaterByGroupId(Long groupId);

	@EntityGraph(attributePaths = {"updatedBy", "updatedBy.user"})
	List<MilestoneProgress> findByAssignmentMilestoneId(Long milestoneId);
}
