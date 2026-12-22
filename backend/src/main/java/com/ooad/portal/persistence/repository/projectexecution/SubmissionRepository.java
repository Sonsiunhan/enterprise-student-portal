package com.ooad.portal.persistence.repository.projectexecution;

import com.ooad.portal.domain.projectexecution.Submission;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

	@EntityGraph(attributePaths = {"file", "submittedBy", "submittedBy.user"})
	List<Submission> findWithDetailsByGroupIdAndAssignmentMilestoneIdOrderByVersionNumberDesc(Long groupId,
			Long assignmentMilestoneId);

	@EntityGraph(attributePaths = {"file", "submittedBy", "submittedBy.user", "group", "assignmentMilestone"})
	Optional<Submission> findWithDetailsByIdempotencyKey(String idempotencyKey);

	@EntityGraph(attributePaths = {"group", "assignmentMilestone"})
	List<Submission> findByAssignmentMilestoneAssignmentIdOrderByVersionNumberDesc(Long assignmentId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Submission> findForEvaluationById(Long id);

	@EntityGraph(attributePaths = {"file", "submittedBy", "submittedBy.user", "group"})
	@Query("""
			select s from Submission s
			where s.assignmentMilestone.sourceMilestone.id = :milestoneId
			and s.assignmentMilestone.assignment.reception.requirement.enterprise.userId = :userId
			and s.group.assignment = s.assignmentMilestone.assignment
			and s.versionNumber = (select max(v.versionNumber) from Submission v
			where v.group = s.group and v.assignmentMilestone = s.assignmentMilestone)
			order by s.group.name, s.group.id, s.assignmentMilestone.id
			""")
	List<Submission> findLatestForEnterprise(@Param("milestoneId") Long milestoneId, @Param("userId") Long userId);

	@EntityGraph(attributePaths = {"file", "submittedBy", "submittedBy.user"})
	List<Submission> findByAssignmentMilestoneIdOrderByVersionNumberDesc(Long milestoneId);
}
