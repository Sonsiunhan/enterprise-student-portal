package com.ooad.portal.services.filestorage.internal.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized MinIO Object Storage connection and bucket configuration.
 *
 * @author @Sonsiunhan
 */
@ConfigurationProperties(prefix = "app.storage.minio")
public record MinioProperties(String endpoint, String accessKey, String secretKey, String bucket) {
}
