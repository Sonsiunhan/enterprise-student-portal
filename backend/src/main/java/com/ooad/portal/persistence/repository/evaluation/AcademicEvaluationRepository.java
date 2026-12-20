package com.ooad.portal.persistence.repository.evaluation;

import com.ooad.portal.domain.evaluation.AcademicEvaluation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link AcademicEvaluation} records, supporting
 * published-only student queries (UC18, P1-10).
 *
 * @author @Sonsiunhan
 */
public interface AcademicEvaluationRepository extends JpaRepository<AcademicEvaluation, Long> {

	Optional<AcademicEvaluation> findBySubmissionId(Long submissionId);

	List<AcademicEvaluation> findBySubmissionGroupIdAndPublishedTrue(Long groupId);

	List<AcademicEvaluation> findBySubmissionAssignmentMilestoneAssignmentId(Long assignmentId);
}
