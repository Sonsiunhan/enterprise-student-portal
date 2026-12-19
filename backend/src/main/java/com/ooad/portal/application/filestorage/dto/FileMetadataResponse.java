package com.ooad.portal.application.filestorage.dto;

import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import java.time.Instant;

/**
 * Immutable public metadata payload returned after uploading a file.
 *
 * @author @Sonsiunhan
 */
public record FileMetadataResponse(Long id, String originalFilename, String contentType, long sizeBytes,
		String sha256Hash, FilePurpose filePurpose, Instant createdAt) {

	public static FileMetadataResponse from(FileMetadata metadata) {
		return new FileMetadataResponse(metadata.getId(), metadata.getOriginalFilename(), metadata.getContentType(),
				metadata.getSizeBytes(), metadata.getSha256Hash(), metadata.getFilePurpose(), metadata.getCreatedAt());
	}
}
