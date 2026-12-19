package com.ooad.portal.application.filestorage.dto;

import com.ooad.portal.services.filestorage.FilePurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload confirming a completed direct-to-MinIO upload so the backend
 * can verify real size, magic bytes (16-byte Range read), and persist metadata.
 *
 * @author @Sonsiunhan
 */
public record ConfirmUploadRequest(@NotBlank(message = "Thiếu mã đối tượng objectKey") String objectKey,
		@NotBlank(message = "Tên tệp không được để trống") String originalFilename, String contentType,
		@NotBlank(message = "Mã băm SHA-256 không được để trống") String sha256Hash,
		@NotNull(message = "Mục đích tải tệp không được để trống") FilePurpose purpose) {
}
