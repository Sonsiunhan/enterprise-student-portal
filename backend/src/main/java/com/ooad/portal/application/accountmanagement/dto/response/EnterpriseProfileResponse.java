package com.ooad.portal.application.accountmanagement.dto.response;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Enterprise;
import com.ooad.portal.domain.accountmanagement.EnterpriseVerificationStatus;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.services.filestorage.FileMetadata;
import java.time.Instant;

/**
 * Immutable API response representing an enterprise partner profile and its
 * verification metadata (UC02, UC04).
 *
 * @author @Sonsiunhan
 */
public record EnterpriseProfileResponse(Long userId, String email, String fullName, String phone,
		AccountStatus accountStatus, String companyName, String taxCode, String representativeName, String website,
		String description, EnterpriseVerificationStatus verificationStatus, String verificationNote, Long proofFileId,
		String proofFileName, String proofFileSha256, Long verifiedByUserId, String verifiedByName, Instant verifiedAt,
		Instant createdAt) {

	public static EnterpriseProfileResponse from(Enterprise enterprise) {
		User user = enterprise.getUser();
		FileMetadata proof = enterprise.getProofFile();
		User verifier = enterprise.getVerifiedBy();
		return new EnterpriseProfileResponse(enterprise.getUserId(), user.getEmail(), user.getFullName(),
				user.getPhone(), user.getStatus(), enterprise.getCompanyName(), enterprise.getTaxCode(),
				enterprise.getRepresentativeName(), enterprise.getWebsite(), enterprise.getDescription(),
				enterprise.getVerificationStatus(), enterprise.getVerificationNote(),
				proof != null ? proof.getId() : null, proof != null ? proof.getOriginalFilename() : null,
				proof != null ? proof.getSha256Hash() : null, verifier != null ? verifier.getId() : null,
				verifier != null ? verifier.getFullName() : null, enterprise.getVerifiedAt(),
				enterprise.getCreatedAt());
	}
}
