package com.ooad.portal.domain.accountmanagement;

import com.ooad.portal.persistence.BaseEntity;
import com.ooad.portal.services.filestorage.FileMetadata;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

/**
 * Enterprise partner profile linked 1-to-1 with {@link User}, tracking legal
 * proof attachment and administrative verification state (UC02, UC04).
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "enterprises")
public class Enterprise extends BaseEntity {

	@Id
	@Column(name = "user_id")
	private Long userId;

	@MapsId
	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id")
	private User user;

	@Column(name = "company_name", nullable = false, length = 255)
	private String companyName;

	@Column(name = "tax_code", nullable = false, unique = true, length = 50)
	private String taxCode;

	@Column(name = "representative_name", nullable = false, length = 150)
	private String representativeName;

	@Column(name = "website", length = 255)
	private String website;

	@Column(name = "description", columnDefinition = "TEXT")
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(name = "verification_status", nullable = false, length = 40)
	private EnterpriseVerificationStatus verificationStatus;

	@Column(name = "verification_note", columnDefinition = "TEXT")
	private String verificationNote;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "proof_file_id")
	private FileMetadata proofFile;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "verified_by")
	private User verifiedBy;

	@Column(name = "verified_at")
	private Instant verifiedAt;

	protected Enterprise() {
	}

	public Enterprise(User user, String companyName, String taxCode, String representativeName, String website,
			String description, FileMetadata proofFile) {
		this.user = user;
		this.companyName = companyName;
		this.taxCode = taxCode;
		this.representativeName = representativeName;
		this.website = website;
		this.description = description;
		this.proofFile = proofFile;
		this.verificationStatus = EnterpriseVerificationStatus.PENDING_VERIFICATION;
	}

	public Long getUserId() {
		return userId;
	}

	public User getUser() {
		return user;
	}

	public String getCompanyName() {
		return companyName;
	}

	public String getTaxCode() {
		return taxCode;
	}

	public String getRepresentativeName() {
		return representativeName;
	}

	public String getWebsite() {
		return website;
	}

	public String getDescription() {
		return description;
	}

	public EnterpriseVerificationStatus getVerificationStatus() {
		return verificationStatus;
	}

	public String getVerificationNote() {
		return verificationNote;
	}

	public FileMetadata getProofFile() {
		return proofFile;
	}

	public User getVerifiedBy() {
		return verifiedBy;
	}

	public Instant getVerifiedAt() {
		return verifiedAt;
	}

	public void updateCompanyProfile(String companyName, String representativeName, String website,
			String description) {
		this.companyName = companyName;
		this.representativeName = representativeName;
		this.website = website;
		this.description = description;
	}

	public void attachProofFile(FileMetadata proofFile) {
		this.proofFile = proofFile;
	}

	/**
	 * Applies an administrative verification decision (UC04).
	 *
	 * @author @Sonsiunhan
	 */
	public void applyVerificationDecision(EnterpriseVerificationStatus decision, String note, User verifier,
			Instant verifiedAt) {
		this.verificationStatus = decision;
		this.verificationNote = note;
		this.verifiedBy = verifier;
		this.verifiedAt = verifiedAt;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Enterprise other)) {
			return false;
		}
		return taxCode != null && Objects.equals(taxCode, other.taxCode);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(taxCode);
	}
}
