package com.ooad.portal.services.filestorage;

/**
 * Storage adapter boundary decoupling {@link FileStorageProxy} from the
 * underlying MinIO SDK so CI tests can run without an external MinIO container
 * ([8] §2.3.3).
 *
 * @author @Sonsiunhan
 */
public interface ObjectStorageClient {

	String getBucketName();

	void putObject(String objectKey, byte[] content, String contentType);

	byte[] getObjectBytes(String objectKey);

	void deleteObject(String objectKey);
}
