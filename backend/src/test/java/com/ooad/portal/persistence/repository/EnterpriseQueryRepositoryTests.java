package com.ooad.portal.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.config.JpaAuditingConfig;
import com.ooad.portal.persistence.repository.accountmanagement.EnterpriseRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Slice tests verifying enterprise search/detail queries and active admin
 * lookup queries for UC02/UC04.
 *
 * @author @Sonsiunhan
 */
@DataJpaTest
@ActiveProfiles("test")
@Import(JpaAuditingConfig.class)
class EnterpriseQueryRepositoryTests {

	@Autowired
	private EnterpriseRepository enterpriseRepository;

	@Autowired
	private UserRepository userRepository;

	@Test
	void searchesEnterprisesByStatusAndKeywordAndFindsActiveAdmins() {
		Page<Enterprise> all = enterpriseRepository.searchEnterprises(null, null, PageRequest.of(0, 10));
		assertThat(all.getTotalElements()).isGreaterThanOrEqualTo(1);
		assertThat(all.getContent().getFirst().getUser().getEmail()).isEqualTo("enterprise@portal.local");

		Page<Enterprise> byTax = enterpriseRepository.searchEnterprises(EnterpriseVerificationStatus.VERIFIED,
				"0100000001", PageRequest.of(0, 10));
		assertThat(byTax.getTotalElements()).isEqualTo(1);

		Page<Enterprise> pending = enterpriseRepository
				.searchEnterprises(EnterpriseVerificationStatus.PENDING_VERIFICATION, null, PageRequest.of(0, 10));
		assertThat(pending.getTotalElements()).isZero();

		List<User> activeAdmins = userRepository.findByRole_CodeAndStatus("ADMIN", AccountStatus.ACTIVE);
		assertThat(activeAdmins).extracting(User::getEmail).contains("admin@portal.local");
	}
}
