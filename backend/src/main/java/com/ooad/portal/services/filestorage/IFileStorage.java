package com.ooad.portal.services.filestorage;

import org.springframework.web.multipart.MultipartFile;

/**
 * Public interface exposed by {@code Services.FileStorage} for uploading,
 * retrieving, deleting, and verifying integrity of stored files ([7] §2.5).
 *
 * @author @Sonsiunhan
 */
public interface IFileStorage {

	FileMetadata uploadFile(MultipartFile file, FilePurpose purpose, Long uploaderUserId);

	FileStream downloadFile(Long fileId);

	PresignedUploadTicket createPresignedUpload(String originalFilename, String contentType, long sizeBytes,
			FilePurpose purpose);

	FileMetadata confirmPresignedUpload(String objectKey, String originalFilename, String contentType,
			String sha256Hash, FilePurpose purpose, Long uploaderUserId);

	PresignedDownloadTicket createPresignedDownload(Long fileId);

	default PresignedDownloadTicket createPresignedPreview(Long fileId) {
		return createPresignedDownload(fileId);
	}

	void deleteFile(Long fileId, Long requesterUserId, boolean isAdmin);

	boolean verifyIntegrity(byte[] content, String expectedSha256);
}
