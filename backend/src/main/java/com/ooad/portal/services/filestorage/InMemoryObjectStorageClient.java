package com.ooad.portal.services.filestorage;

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

	public boolean exists(String objectKey) {
		return objects.containsKey(objectKey);
	}

	public void clear() {
		objects.clear();
	}
}
