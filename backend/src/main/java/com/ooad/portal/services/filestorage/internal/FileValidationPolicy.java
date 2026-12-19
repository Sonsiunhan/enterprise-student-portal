package com.ooad.portal.services.filestorage.internal;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.services.filestorage.FilePurpose;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Enforces purpose-specific file whitelists, 50 MB max file size, filename
 * sanitization, and magic-byte content sniffing ([3] §6.3, P1-02).
 *
 * @author @Sonsiunhan
 */
@Component
public class FileValidationPolicy {

	public static final long MAX_FILE_SIZE_BYTES = 50L * 1024L * 1024L;
	public static final long GROUP_PROJECT_QUOTA_BYTES = 2L * 1024L * 1024L * 1024L;

	private static final Map<FilePurpose, Set<String>> ALLOWED_EXTENSIONS = Map.of(FilePurpose.ENTERPRISE_PROOF,
			Set.of("pdf", "jpg", "jpeg", "png"), FilePurpose.SUBMISSION, Set.of("pdf", "zip", "docx"),
			FilePurpose.LOG_EXPORT, Set.of("csv", "xlsx"), FilePurpose.OTHER,
			Set.of("pdf", "jpg", "jpeg", "png", "zip", "docx"));

	private static final Map<String, Set<String>> ALLOWED_MIME_TYPES = Map.of("pdf", Set.of("application/pdf"), "jpg",
			Set.of("image/jpeg", "image/jpg"), "jpeg", Set.of("image/jpeg", "image/jpg"), "png", Set.of("image/png"),
			"zip", Set.of("application/zip", "application/x-zip-compressed", "application/octet-stream"), "docx",
			Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/zip",
					"application/octet-stream"),
			"csv", Set.of("text/csv", "text/plain", "application/vnd.ms-excel"), "xlsx",
			Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream"));

	/**
	 * Validates size, extension, MIME type, and magic-byte header for the target
	 * {@link FilePurpose} and returns a sanitized filename.
	 *
	 * @author @Sonsiunhan
	 */
	public String validateAndSanitize(String originalFilename, String contentType, byte[] content,
			FilePurpose purpose) {
		if (content == null || content.length == 0) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Tệp tải lên không được để trống");
		}
		String sanitizedName = validateMetadataForPresign(originalFilename, contentType, content.length, purpose);
		validateMagicBytesHeader(sanitizedName, content);
		return sanitizedName;
	}

	/**
	 * Validates declared file metadata before issuing a presigned upload URL (zero
	 * file bytes loaded into JVM memory).
	 *
	 * @author @Sonsiunhan
	 */
	public String validateMetadataForPresign(String originalFilename, String contentType, long sizeBytes,
			FilePurpose purpose) {
		if (sizeBytes <= 0) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Tệp tải lên không được để trống");
		}
		if (sizeBytes > MAX_FILE_SIZE_BYTES) {
			throw new BusinessException(ErrorCode.PAYLOAD_TOO_LARGE);
		}
		if (purpose == null) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mục đích tải tệp không hợp lệ");
		}

		String sanitizedName = sanitizeFilename(originalFilename);
		String ext = extractExtension(sanitizedName);

		Set<String> allowedExts = ALLOWED_EXTENSIONS.getOrDefault(purpose, Set.of());
		if (!allowedExts.contains(ext)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Định dạng tệp '." + ext + "' không được phép cho mục đích " + purpose.name());
		}

		if (contentType != null && !contentType.isBlank()) {
			String normalizedMime = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
			Set<String> allowedMimes = ALLOWED_MIME_TYPES.getOrDefault(ext, Set.of());
			if (!allowedMimes.contains(normalizedMime)) {
				throw new BusinessException(ErrorCode.BAD_REQUEST, "Kiểu nội dung MIME của tệp không hợp lệ");
			}
		}
		return sanitizedName;
	}

	/**
	 * Validates magic-byte signature using only the leading header bytes fetched
	 * via an object-storage Range request.
	 *
	 * @author @Sonsiunhan
	 */
	public void validateMagicBytesHeader(String sanitizedFilename, byte[] headerBytes) {
		String ext = extractExtension(sanitizedFilename);
		if (headerBytes == null || !matchesMagicBytes(ext, headerBytes)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Nội dung tệp không khớp với phần mở rộng '." + ext + "'");
		}
	}

	public String validateAndNormalizeSha256(String sha256Hash) {
		if (sha256Hash == null || !sha256Hash.trim().matches("^[0-9a-fA-F]{64}$")) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mã băm SHA-256 phải gồm đúng 64 ký tự thập lục phân");
		}
		return sha256Hash.trim().toLowerCase(Locale.ROOT);
	}

	private String sanitizeFilename(String originalFilename) {
		if (originalFilename == null || originalFilename.isBlank()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Tên tệp không hợp lệ");
		}
		String baseName = originalFilename.replace('\\', '/');
		int lastSlash = baseName.lastIndexOf('/');
		if (lastSlash >= 0) {
			baseName = baseName.substring(lastSlash + 1);
		}
		baseName = baseName.replaceAll("[\\r\\n\\t]", "").trim();
		if (baseName.isEmpty() || baseName.equals(".") || baseName.equals("..")) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Tên tệp không hợp lệ");
		}
		return baseName;
	}

	private String extractExtension(String filename) {
		int dotIndex = filename.lastIndexOf('.');
		if (dotIndex <= 0 || dotIndex == filename.length() - 1) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Tệp tải lên phải có phần mở rộng hợp lệ");
		}
		return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
	}

	private boolean matchesMagicBytes(String ext, byte[] bytes) {
		return switch (ext) {
			case "pdf" -> bytes.length >= 4 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F';
			case "jpg", "jpeg" -> bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8
					&& (bytes[2] & 0xFF) == 0xFF;
			case "png" ->
				bytes.length >= 4 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
			case "zip", "docx", "xlsx" -> bytes.length >= 4 && bytes[0] == 'P' && bytes[1] == 'K'
					&& (bytes[2] == 0x03 || bytes[2] == 0x05 || bytes[2] == 0x07);
			case "csv" -> true;
			default -> false;
		};
	}
}
