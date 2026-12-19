package com.ooad.portal.services.filestorage;

/**
 * Immutable ticket returned to authenticated clients for direct-from-MinIO
 * presigned GET downloads along with the stored SHA-256 checksum.
 *
 * @author @Sonsiunhan
 */
public record PresignedDownloadTicket(String downloadUrl, Long fileId, String originalFilename, String contentType,
		long sizeBytes, String sha256Hash, int expiresInSeconds) {
}
