package com.ooad.portal.services.filestorage.internal.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

/**
 * Externalized MinIO Object Storage connection and bucket configuration.
 *
 * @author @Sonsiunhan
 */
@ConfigurationProperties(prefix = "app.storage.minio")
public record MinioProperties(String endpoint, String publicEndpoint, String accessKey, String secretKey,
		String bucket) {

	@ConstructorBinding
	public MinioProperties {
	}

	public MinioProperties(String endpoint, String accessKey, String secretKey, String bucket) {
		this(endpoint, null, accessKey, secretKey, bucket);
	}

	public String resolvedPublicEndpoint() {
		return publicEndpoint != null && !publicEndpoint.isBlank() ? publicEndpoint : endpoint;
	}
}
