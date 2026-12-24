package com.ooad.portal.services.filestorage.internal.storage;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.http.Method;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ContentDisposition;
import org.springframework.stereotype.Component;

/**
 * MinIO-backed {@link ObjectStorageClient} active in non-test environments ([8]
 * §2.3.3).
 *
 * @author @Sonsiunhan
 */
@Component
@Profile("!test")
@EnableConfigurationProperties(MinioProperties.class)
public class MinioObjectStorageClient implements ObjectStorageClient {

	private static final Logger log = LoggerFactory.getLogger(MinioObjectStorageClient.class);

	private final MinioProperties properties;
	private final MinioClient minioClient;
	private final MinioClient presignClient;
	private volatile boolean bucketReady;

	public MinioObjectStorageClient(MinioProperties properties) {
		this.properties = properties;
		this.minioClient = MinioClient.builder().endpoint(properties.endpoint())
				.credentials(properties.accessKey(), properties.secretKey()).build();
		String publicEndpoint = properties.resolvedPublicEndpoint();
		this.presignClient = publicEndpoint.equals(properties.endpoint())
				? this.minioClient
				: MinioClient.builder().endpoint(publicEndpoint).region("us-east-1")
						.credentials(properties.accessKey(), properties.secretKey()).build();
	}

	@Override
	public String getBucketName() {
		return properties.bucket();
	}

	/**
	 * Uploads binary content to the configured MinIO bucket, creating the bucket on
	 * first use if absent.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	public void putObject(String objectKey, byte[] content, String contentType) {
		try {
			ensureBucketExists();
			try (InputStream stream = new ByteArrayInputStream(content)) {
				minioClient.putObject(PutObjectArgs.builder().bucket(properties.bucket()).object(objectKey)
						.stream(stream, content.length, -1).contentType(contentType).build());
			}
		} catch (Exception ex) {
			log.error("Failed to upload object '{}' to MinIO bucket '{}'", objectKey, properties.bucket(), ex);
			throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Không thể lưu tệp lên hệ thống lưu trữ");
		}
	}

	@Override
	public byte[] getObjectBytes(String objectKey) {
		try (InputStream stream = minioClient
				.getObject(GetObjectArgs.builder().bucket(properties.bucket()).object(objectKey).build())) {
			return stream.readAllBytes();
		} catch (Exception ex) {
			log.error("Failed to read object '{}' from MinIO bucket '{}'", objectKey, properties.bucket(), ex);
			throw new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tệp trên hệ thống lưu trữ");
		}
	}

	@Override
	public void deleteObject(String objectKey) {
		try {
			minioClient.removeObject(RemoveObjectArgs.builder().bucket(properties.bucket()).object(objectKey).build());
		} catch (Exception ex) {
			log.warn("Failed to delete object '{}' from MinIO bucket '{}'", objectKey, properties.bucket(), ex);
		}
	}

	@Override
	public String generatePresignedPutUrl(String objectKey, String contentType, int expirySeconds) {
		try {
			ensureBucketExists();
			return presignClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.PUT)
					.bucket(properties.bucket()).object(objectKey).expiry(expirySeconds, TimeUnit.SECONDS).build());
		} catch (Exception ex) {
			log.error("Failed to generate presigned PUT URL for '{}'", objectKey, ex);
			throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Không thể tạo liên kết tải tệp lên");
		}
	}

	@Override
	public String generatePresignedGetUrl(String objectKey, String originalFilename, int expirySeconds) {
		try {
			String disposition = ContentDisposition.attachment().filename(originalFilename, StandardCharsets.UTF_8)
					.build().toString();
			return presignClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.GET)
					.bucket(properties.bucket()).object(objectKey).expiry(expirySeconds, TimeUnit.SECONDS)
					.extraQueryParams(Map.of("response-content-disposition", disposition)).build());
		} catch (Exception ex) {
			log.error("Failed to generate presigned GET URL for '{}'", objectKey, ex);
			throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Không thể tạo liên kết tải tệp xuống");
		}
	}

	@Override
	public String generatePresignedInlineGetUrl(String objectKey, String originalFilename, String contentType,
			int expirySeconds) {
		try {
			String disposition = ContentDisposition.inline().filename(originalFilename, StandardCharsets.UTF_8).build()
					.toString();
			Map<String, String> params = contentType != null && !contentType.isBlank()
					? Map.of("response-content-disposition", disposition, "response-content-type", contentType)
					: Map.of("response-content-disposition", disposition);
			return presignClient.getPresignedObjectUrl(
					GetPresignedObjectUrlArgs.builder().method(Method.GET).bucket(properties.bucket()).object(objectKey)
							.expiry(expirySeconds, TimeUnit.SECONDS).extraQueryParams(params).build());
		} catch (Exception ex) {
			log.error("Failed to generate presigned inline preview URL for '{}'", objectKey, ex);
			throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Không thể tạo liên kết xem trước tệp");
		}
	}

	@Override
	public long statObjectSize(String objectKey) {
		try {
			StatObjectResponse stat = minioClient
					.statObject(StatObjectArgs.builder().bucket(properties.bucket()).object(objectKey).build());
			return stat.size();
		} catch (Exception ex) {
			log.warn("Object '{}' not found during stat on bucket '{}'", objectKey, properties.bucket(), ex);
			throw new BusinessException(ErrorCode.NOT_FOUND, "Tệp chưa được tải lên hệ thống lưu trữ");
		}
	}

	@Override
	public byte[] readObjectHeader(String objectKey, int maxBytes) {
		try (InputStream stream = minioClient.getObject(GetObjectArgs.builder().bucket(properties.bucket())
				.object(objectKey).offset(0L).length((long) maxBytes).build())) {
			return stream.readAllBytes();
		} catch (Exception ex) {
			log.warn("Failed to read header bytes for object '{}'", objectKey, ex);
			throw new BusinessException(ErrorCode.NOT_FOUND, "Không thể đọc phần đầu tệp trên hệ thống lưu trữ");
		}
	}

	private synchronized void ensureBucketExists() throws Exception {
		if (bucketReady) {
			return;
		}
		boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(properties.bucket()).build());
		if (!exists) {
			minioClient.makeBucket(MakeBucketArgs.builder().bucket(properties.bucket()).build());
		}
		bucketReady = true;
	}
}
