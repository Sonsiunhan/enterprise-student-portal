package com.ooad.portal.services.filestorage;

import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Objects;

/**
 * Persistent metadata record for an object stored in MinIO Object Storage,
 * including its SHA-256 integrity hash.
 *
 * @author @Sonsiunhan
 */
@Entity
@Table(name = "file_metadata")
public class FileMetadata extends BaseEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "object_key", nullable = false, unique = true, length = 500)
	private String objectKey;

	@Column(name = "bucket_name", nullable = false, length = 100)
	private String bucketName;

	@Column(name = "original_filename", nullable = false, length = 255)
	private String originalFilename;

	@Column(name = "content_type", nullable = false, length = 150)
	private String contentType;

	@Column(name = "size_bytes", nullable = false)
	private long sizeBytes;

	@Column(name = "sha256_hash", nullable = false, length = 64)
	private String sha256Hash;

	@Enumerated(EnumType.STRING)
	@Column(name = "file_purpose", nullable = false, length = 40)
	private FilePurpose filePurpose;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "uploaded_by")
	private User uploadedBy;

	protected FileMetadata() {
	}

	public FileMetadata(String objectKey, String bucketName, String originalFilename, String contentType,
			long sizeBytes, String sha256Hash, FilePurpose filePurpose, User uploadedBy) {
		this.objectKey = objectKey;
		this.bucketName = bucketName;
		this.originalFilename = originalFilename;
		this.contentType = contentType;
		this.sizeBytes = sizeBytes;
		this.sha256Hash = sha256Hash;
		this.filePurpose = filePurpose;
		this.uploadedBy = uploadedBy;
	}

	public Long getId() {
		return id;
	}

	public String getObjectKey() {
		return objectKey;
	}

	public String getBucketName() {
		return bucketName;
	}

	public String getOriginalFilename() {
		return originalFilename;
	}

	public String getContentType() {
		return contentType;
	}

	public long getSizeBytes() {
		return sizeBytes;
	}

	public String getSha256Hash() {
		return sha256Hash;
	}

	public FilePurpose getFilePurpose() {
		return filePurpose;
	}

	public User getUploadedBy() {
		return uploadedBy;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof FileMetadata other)) {
			return false;
		}
		return objectKey != null && Objects.equals(objectKey, other.objectKey);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(objectKey);
	}
}
