package com.ooad.portal.persistence.repository.projectexecution;

import com.ooad.portal.domain.projectexecution.Submission;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for versioned {@link Submission} records.
 *
 * @author @Sonsiunhan
 */
public interface SubmissionRepository extends JpaRepository<Submission, Long> {

	List<Submission> findByGroupIdAndAssignmentMilestoneIdOrderByVersionNumberDesc(Long groupId,
			Long assignmentMilestoneId);

	Optional<Submission> findByIdempotencyKey(String idempotencyKey);

	long countByGroupIdAndAssignmentMilestoneId(Long groupId, Long assignmentMilestoneId);

	boolean existsByAssignmentMilestoneAssignmentId(Long assignmentId);

	boolean existsByGroupId(Long groupId);
}
