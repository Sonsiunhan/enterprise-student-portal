package com.ooad.portal.services.filestorage.internal.storage;

/**
 * Storage adapter boundary decoupling
 * {@link com.ooad.portal.services.filestorage.internal.FileStorageProxy} from
 * the underlying MinIO SDK so CI tests can run without an external MinIO
 * container ([8] §2.3.3).
 *
 * @author @Sonsiunhan
 */
public interface ObjectStorageClient {

	String getBucketName();

	void putObject(String objectKey, byte[] content, String contentType);

	byte[] getObjectBytes(String objectKey);

	void deleteObject(String objectKey);

	String generatePresignedPutUrl(String objectKey, String contentType, int expirySeconds);

	String generatePresignedGetUrl(String objectKey, String originalFilename, int expirySeconds);

	default String generatePresignedInlineGetUrl(String objectKey, String originalFilename, String contentType,
			int expirySeconds) {
		return generatePresignedGetUrl(objectKey, originalFilename, expirySeconds);
	}

	long statObjectSize(String objectKey);

	byte[] readObjectHeader(String objectKey, int maxBytes);
}
