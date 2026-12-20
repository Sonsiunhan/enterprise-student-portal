package com.ooad.portal.persistence.repository.requirementmanagement;

import com.ooad.portal.domain.requirementmanagement.Requirement;
import com.ooad.portal.domain.requirementmanagement.RequirementStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link Requirement} records. Uses dynamic
 * {@link Specification} queries for multi-criteria filtering to remain strictly
 * compatible with PostgreSQL parameter type inference.
 *
 * @author @Sonsiunhan
 */
public interface RequirementRepository extends JpaRepository<Requirement, Long>, JpaSpecificationExecutor<Requirement> {

	Page<Requirement> findByEnterpriseUserId(Long enterpriseId, Pageable pageable);

	Page<Requirement> findByStatus(RequirementStatus status, Pageable pageable);

	@EntityGraph(attributePaths = {"enterprise"})
	Optional<Requirement> findWithEnterpriseById(Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM Requirement r JOIN FETCH r.enterprise WHERE r.id = :id")
	Optional<Requirement> findByIdForUpdate(@Param("id") Long id);

	@Override
	@EntityGraph(attributePaths = {"enterprise"})
	Page<Requirement> findAll(Specification<Requirement> spec, Pageable pageable);

	/**
	 * Searches published requirements dynamically across optional filters without
	 * binding null parameters in PostgreSQL functions.
	 *
	 * @author @Sonsiunhan
	 */
	default Page<Requirement> searchPublicRequirements(RequirementStatus status, String keyword, String domainTag,
			Long enterpriseId, String enterpriseName, Instant minDeadline, Pageable pageable) {
		Specification<Requirement> spec = (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("status"), status));
			if (domainTag != null && !domainTag.isBlank()) {
				predicates.add(cb.equal(cb.lower(cb.coalesce(root.get("domainTag"), "")),
						domainTag.trim().toLowerCase(Locale.ROOT)));
			}
			if (enterpriseId != null) {
				predicates.add(cb.equal(root.get("enterprise").get("userId"), enterpriseId));
			}
			if (enterpriseName != null && !enterpriseName.isBlank()) {
				String pattern = "%" + enterpriseName.trim().toLowerCase(Locale.ROOT) + "%";
				predicates.add(cb.like(cb.lower(root.get("enterprise").get("companyName")), pattern));
			}
			if (minDeadline != null) {
				predicates.add(cb.or(cb.isNull(root.get("registrationDeadline")),
						cb.greaterThanOrEqualTo(root.get("registrationDeadline"), minDeadline)));
			}
			if (keyword != null && !keyword.isBlank()) {
				String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
				predicates.add(cb.or(cb.like(cb.lower(root.get("title")), pattern),
						cb.like(cb.lower(root.get("description")), pattern),
						cb.like(cb.lower(cb.coalesce(root.get("objective"), "")), pattern),
						cb.like(cb.lower(cb.coalesce(root.get("techStack"), "")), pattern)));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
		Pageable ordered = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
				Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
		return findAll(spec, ordered);
	}

	/**
	 * Searches requirements owned by a specific enterprise across optional status
	 * and keyword filters.
	 *
	 * @author @Sonsiunhan
	 */
	default Page<Requirement> searchEnterpriseRequirements(Long enterpriseId, RequirementStatus status, String keyword,
			Pageable pageable) {
		Specification<Requirement> spec = (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("enterprise").get("userId"), enterpriseId));
			if (status != null) {
				predicates.add(cb.equal(root.get("status"), status));
			}
			if (keyword != null && !keyword.isBlank()) {
				String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
				predicates.add(cb.or(cb.like(cb.lower(root.get("title")), pattern),
						cb.like(cb.lower(cb.coalesce(root.get("domainTag"), "")), pattern)));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
		Pageable ordered = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
				Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
		return findAll(spec, ordered);
	}
}
