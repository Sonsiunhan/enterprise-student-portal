package com.ooad.portal.persistence.repository.accountmanagement;

import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Persistence repository for {@link Enterprise} partner profiles.
 *
 * @author @Sonsiunhan
 */
public interface EnterpriseRepository extends JpaRepository<Enterprise, Long> {

	Optional<Enterprise> findByTaxCode(String taxCode);

	boolean existsByTaxCode(String taxCode);

	Page<Enterprise> findByVerificationStatus(EnterpriseVerificationStatus status, Pageable pageable);

	@EntityGraph(attributePaths = {"user", "proofFile", "verifiedBy"})
	Optional<Enterprise> findDetailByUserId(Long userId);

	@EntityGraph(attributePaths = {"user", "proofFile", "verifiedBy"})
	@Query("""
			SELECT e FROM Enterprise e
			WHERE (:status IS NULL OR e.verificationStatus = :status)
			  AND (:keyword IS NULL OR :keyword = ''
			       OR LOWER(e.companyName) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(e.taxCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
			       OR LOWER(e.user.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
			ORDER BY e.createdAt DESC
			""")
	Page<Enterprise> searchEnterprises(@Param("status") EnterpriseVerificationStatus status,
			@Param("keyword") String keyword, Pageable pageable);
}
