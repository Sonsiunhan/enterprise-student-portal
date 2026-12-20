package com.ooad.portal.services.filestorage;

/**
 * Immutable ticket returned to clients for direct-to-MinIO presigned PUT
 * uploads (zero file bytes routed through backend JVM memory).
 *
 * @author @Sonsiunhan
 */
public record PresignedUploadTicket(String uploadUrl, String objectKey, String bucket, String sanitizedFilename,
		String contentType, int expiresInSeconds) {
}
