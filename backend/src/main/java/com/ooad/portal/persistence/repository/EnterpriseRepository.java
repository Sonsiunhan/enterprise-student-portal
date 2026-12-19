package com.ooad.portal.persistence.repository;

import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence repository for {@link Enterprise} partner profiles.
 *
 * @author @Sonsiunhan
 */
public interface EnterpriseRepository extends JpaRepository<Enterprise, Long> {

	Optional<Enterprise> findByTaxCode(String taxCode);

	boolean existsByTaxCode(String taxCode);

	Page<Enterprise> findByVerificationStatus(EnterpriseVerificationStatus status, Pageable pageable);
}
