package com.ooad.portal.persistence.repository.requirementmanagement;

import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link Requirement} records.
 *
 * @author @Sonsiunhan
 */
public interface RequirementRepository extends JpaRepository<Requirement, Long> {

	Page<Requirement> findByEnterpriseUserId(Long enterpriseId, Pageable pageable);

	Page<Requirement> findByStatus(RequirementStatus status, Pageable pageable);

	@EntityGraph(attributePaths = {"enterprise"})
	Optional<Requirement> findWithEnterpriseById(Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM Requirement r JOIN FETCH r.enterprise WHERE r.id = :id")
	Optional<Requirement> findByIdForUpdate(@Param("id") Long id);

	@EntityGraph(attributePaths = {"enterprise"})
	@Query("""
			SELECT r FROM Requirement r
			WHERE r.status = :status
			  AND (:domainTag IS NULL OR :domainTag = '' OR LOWER(COALESCE(r.domainTag, '')) = LOWER(:domainTag))
			  AND (:enterpriseId IS NULL OR r.enterprise.userId = :enterpriseId)
			  AND (:enterpriseName IS NULL OR :enterpriseName = ''
			       OR LOWER(r.enterprise.companyName) LIKE LOWER(CONCAT('%', :enterpriseName, '%')))
			  AND (:minDeadline IS NULL OR r.registrationDeadline IS NULL OR r.registrationDeadline >= :minDeadline)
			  AND (:keyword IS NULL OR :keyword = ''
			       OR LOWER(r.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(r.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(COALESCE(r.objective, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(COALESCE(r.techStack, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
			ORDER BY r.createdAt DESC, r.id DESC
			""")
	Page<Requirement> searchPublicRequirements(@Param("status") RequirementStatus status,
			@Param("keyword") String keyword, @Param("domainTag") String domainTag,
			@Param("enterpriseId") Long enterpriseId, @Param("enterpriseName") String enterpriseName,
			@Param("minDeadline") Instant minDeadline, Pageable pageable);

	@EntityGraph(attributePaths = {"enterprise"})
	@Query("""
			SELECT r FROM Requirement r
			WHERE r.enterprise.userId = :enterpriseId
			  AND (:status IS NULL OR r.status = :status)
			  AND (:keyword IS NULL OR :keyword = ''
			       OR LOWER(r.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(COALESCE(r.domainTag, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
			ORDER BY r.createdAt DESC, r.id DESC
			""")
	Page<Requirement> searchEnterpriseRequirements(@Param("enterpriseId") Long enterpriseId,
			@Param("status") RequirementStatus status, @Param("keyword") String keyword, Pageable pageable);
}
