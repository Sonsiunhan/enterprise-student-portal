package com.ooad.portal.persistence.repository.evaluation;

import com.ooad.portal.domain.evaluation.EnterpriseAcceptance;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link EnterpriseAcceptance} records.
 *
 * @author @Sonsiunhan
 */
public interface EnterpriseAcceptanceRepository extends JpaRepository<EnterpriseAcceptance, Long> {

	Optional<EnterpriseAcceptance> findBySubmissionId(Long submissionId);

	@EntityGraph(attributePaths = {"submission"})
	List<EnterpriseAcceptance> findBySubmissionGroupId(Long groupId);

	List<EnterpriseAcceptance> findBySubmissionAssignmentMilestoneAssignmentId(Long assignmentId);

	List<EnterpriseAcceptance> findBySubmissionIdIn(List<Long> submissionIds);
}
