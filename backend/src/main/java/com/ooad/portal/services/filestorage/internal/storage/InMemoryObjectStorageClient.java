package com.ooad.portal.services.filestorage.internal.storage;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * In-memory {@link ObjectStorageClient} used under the {@code test} profile so
 * CI and local Maven tests run without requiring a live MinIO server.
 *
 * @author @Sonsiunhan
 */
@Component
@Profile("test")
@EnableConfigurationProperties(MinioProperties.class)
public class InMemoryObjectStorageClient implements ObjectStorageClient {

	private final MinioProperties properties;
	private final Map<String, byte[]> objects = new ConcurrentHashMap<>();

	public InMemoryObjectStorageClient(MinioProperties properties) {
		this.properties = properties;
	}

	@Override
	public String getBucketName() {
		return properties.bucket();
	}

	@Override
	public void putObject(String objectKey, byte[] content, String contentType) {
		objects.put(objectKey, content.clone());
	}

	@Override
	public byte[] getObjectBytes(String objectKey) {
		byte[] bytes = objects.get(objectKey);
		if (bytes == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tệp trên hệ thống lưu trữ");
		}
		return bytes.clone();
	}

	@Override
	public void deleteObject(String objectKey) {
		objects.remove(objectKey);
	}

	@Override
	public String generatePresignedPutUrl(String objectKey, String contentType, int expirySeconds) {
		return properties.endpoint() + "/" + properties.bucket() + "/" + objectKey + "?X-Amz-Expires=" + expirySeconds
				+ "&method=PUT";
	}

	@Override
	public String generatePresignedGetUrl(String objectKey, String originalFilename, int expirySeconds) {
		return properties.endpoint() + "/" + properties.bucket() + "/" + objectKey + "?X-Amz-Expires=" + expirySeconds
				+ "&method=GET";
	}

	@Override
	public long statObjectSize(String objectKey) {
		byte[] bytes = objects.get(objectKey);
		if (bytes == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND, "Tệp chưa được tải lên hệ thống lưu trữ");
		}
		return bytes.length;
	}

	@Override
	public byte[] readObjectHeader(String objectKey, int maxBytes) {
		byte[] bytes = objects.get(objectKey);
		if (bytes == null) {
			throw new BusinessException(ErrorCode.NOT_FOUND, "Không thể đọc phần đầu tệp trên hệ thống lưu trữ");
		}
		int len = Math.min(bytes.length, Math.max(0, maxBytes));
		byte[] header = new byte[len];
		System.arraycopy(bytes, 0, header, 0, len);
		return header;
	}

	public boolean exists(String objectKey) {
		return objects.containsKey(objectKey);
	}

	public void clear() {
		objects.clear();
	}
}
