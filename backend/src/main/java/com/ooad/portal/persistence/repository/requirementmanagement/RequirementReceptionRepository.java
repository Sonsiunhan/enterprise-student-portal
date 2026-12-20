package com.ooad.portal.persistence.repository.requirementmanagement;

import com.ooad.portal.domain.requirementmanagement.RequirementReception;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link RequirementReception} records.
 *
 * @author @Sonsiunhan
 */
public interface RequirementReceptionRepository extends JpaRepository<RequirementReception, Long> {

	boolean existsByRequirementIdAndLecturerUserId(Long requirementId, Long lecturerId);

	boolean existsByRequirementId(Long requirementId);

	long countByRequirementId(Long requirementId);

	Optional<RequirementReception> findByRequirementIdAndLecturerUserId(Long requirementId, Long lecturerId);

	List<RequirementReception> findByLecturerUserId(Long lecturerId);

	@EntityGraph(attributePaths = {"requirement", "requirement.enterprise"})
	List<RequirementReception> findWithRequirementByLecturerUserIdOrderByReceivedAtDesc(Long lecturerId);

	@EntityGraph(attributePaths = {"lecturer", "lecturer.user"})
	List<RequirementReception> findWithLecturerByRequirementId(Long requirementId);

	@EntityGraph(attributePaths = {"requirement", "requirement.enterprise", "lecturer"})
	Optional<RequirementReception> findWithDetailsById(Long id);
}
