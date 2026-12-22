package com.ooad.portal.persistence.repository.evaluation;

import com.ooad.portal.domain.evaluation.AcademicEvaluation;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Persistence repository for {@link AcademicEvaluation} records, supporting
 * published-only student queries (UC18, P1-10).
 *
 * @author @Sonsiunhan
 */
public interface AcademicEvaluationRepository extends JpaRepository<AcademicEvaluation, Long> {

	Optional<AcademicEvaluation> findBySubmissionId(Long submissionId);

	@EntityGraph(attributePaths = {"submission"})
	List<AcademicEvaluation> findBySubmissionGroupIdAndPublishedTrue(Long groupId);

	List<AcademicEvaluation> findBySubmissionAssignmentMilestoneAssignmentId(Long assignmentId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<AcademicEvaluation> findForPublicationById(Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<AcademicEvaluation> findForUpdateBySubmissionId(Long submissionId);

	List<AcademicEvaluation> findBySubmissionAssignmentMilestoneId(Long milestoneId);
}
