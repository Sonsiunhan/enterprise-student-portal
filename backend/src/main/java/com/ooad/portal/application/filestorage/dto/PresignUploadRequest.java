package com.ooad.portal.application.filestorage.dto;

import com.ooad.portal.services.filestorage.FilePurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Request payload for obtaining a short-lived MinIO presigned PUT URL (zero
 * file bytes routed through backend memory).
 *
 * @author @Sonsiunhan
 */
public record PresignUploadRequest(@NotBlank(message = "Tên tệp không được để trống") String originalFilename,
		String contentType, @NotNull(message = "Kích thước tệp không được để trống") @Positive Long sizeBytes,
		@NotNull(message = "Mục đích tải tệp không được để trống") FilePurpose purpose) {
}
