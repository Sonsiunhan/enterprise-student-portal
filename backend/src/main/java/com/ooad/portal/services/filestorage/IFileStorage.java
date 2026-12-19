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

	void deleteFile(Long fileId, Long requesterUserId, boolean isAdmin);

	boolean verifyIntegrity(byte[] content, String expectedSha256);
}
