package com.ooad.portal.services.filestorage.internal;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.filestorage.FileStream;
import com.ooad.portal.services.filestorage.IFileStorage;
import com.ooad.portal.services.filestorage.PresignedDownloadTicket;
import com.ooad.portal.services.filestorage.PresignedUploadTicket;
import com.ooad.portal.services.filestorage.internal.storage.ObjectStorageClient;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Subsystem proxy implementing {@link IFileStorage} with SHA-256 integrity
 * verification and compensating MinIO deletion on database failure ([7] §2.5,
 * [8] §2.3.3.2).
 *
 * @author @Sonsiunhan
 */
@Service
public class FileStorageProxy implements IFileStorage {

	private static final Logger log = LoggerFactory.getLogger(FileStorageProxy.class);
	private static final int PRESIGN_UPLOAD_EXPIRY_SECONDS = 600;
	private static final int PRESIGN_DOWNLOAD_EXPIRY_SECONDS = 300;
	private static final int MAGIC_HEADER_READ_BYTES = 16;
	private static final DateTimeFormatter YEAR_MONTH_FMT = DateTimeFormatter.ofPattern("yyyy/MM")
			.withZone(ZoneOffset.UTC);

	private final ObjectStorageClient objectStorageClient;
	private final FileMetadataRepository fileMetadataRepository;
	private final UserRepository userRepository;
	private final FileValidationPolicy validationPolicy;

	public FileStorageProxy(ObjectStorageClient objectStorageClient, FileMetadataRepository fileMetadataRepository,
			UserRepository userRepository, FileValidationPolicy validationPolicy) {
		this.objectStorageClient = objectStorageClient;
		this.fileMetadataRepository = fileMetadataRepository;
		this.userRepository = userRepository;
		this.validationPolicy = validationPolicy;
	}

	/**
	 * Validates, hashes (SHA-256), uploads to object storage, and persists metadata
	 * with compensating object removal if persistence fails.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional
	public FileMetadata uploadFile(MultipartFile file, FilePurpose purpose, Long uploaderUserId) {
		if (file == null) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Tệp tải lên không được để trống");
		}
		byte[] content = readBytes(file);
		String sanitizedName = validationPolicy.validateAndSanitize(file.getOriginalFilename(), file.getContentType(),
				content, purpose);
		String contentType = resolveContentType(file.getContentType());

		String sha256 = computeSha256Hex(content);
		String objectKey = buildObjectKey(purpose, sanitizedName);
		User uploader = uploaderUserId != null ? userRepository.findById(uploaderUserId).orElse(null) : null;

		objectStorageClient.putObject(objectKey, content, contentType);
		try {
			FileMetadata metadata = new FileMetadata(objectKey, objectStorageClient.getBucketName(), sanitizedName,
					contentType, content.length, sha256, purpose, uploader);
			return fileMetadataRepository.saveAndFlush(metadata);
		} catch (RuntimeException ex) {
			log.error("Database metadata persistence failed for '{}'; executing compensating storage delete", objectKey,
					ex);
			objectStorageClient.deleteObject(objectKey);
			throw ex;
		}
	}

	/**
	 * Retrieves stored file bytes and verifies SHA-256 integrity before returning
	 * the stream.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional(readOnly = true)
	public FileStream downloadFile(Long fileId) {
		FileMetadata metadata = fileMetadataRepository.findById(fileId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tệp yêu cầu"));
		byte[] bytes = objectStorageClient.getObjectBytes(metadata.getObjectKey());
		if (!verifyIntegrity(bytes, metadata.getSha256Hash())) {
			throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Tệp không đảm bảo tính toàn vẹn dữ liệu");
		}
		return new FileStream(metadata, bytes);
	}

	/**
	 * Validates declared metadata and issues a short-lived MinIO presigned PUT URL
	 * so large files bypass backend JVM memory entirely.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	public PresignedUploadTicket createPresignedUpload(String originalFilename, String contentType, long sizeBytes,
			FilePurpose purpose) {
		String sanitizedName = validationPolicy.validateMetadataForPresign(originalFilename, contentType, sizeBytes,
				purpose);
		String resolvedContentType = resolveContentType(contentType);
		String objectKey = buildObjectKey(purpose, sanitizedName);
		String uploadUrl = objectStorageClient.generatePresignedPutUrl(objectKey, resolvedContentType,
				PRESIGN_UPLOAD_EXPIRY_SECONDS);
		return new PresignedUploadTicket(uploadUrl, objectKey, objectStorageClient.getBucketName(), sanitizedName,
				resolvedContentType, PRESIGN_UPLOAD_EXPIRY_SECONDS);
	}

	/**
	 * Finalizes a direct-to-MinIO upload by checking real object size via
	 * {@code statObject}, verifying magic bytes via a 16-byte Range read, and
	 * persisting {@link FileMetadata}. Deletes the object immediately if any check
	 * or database write fails.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional
	public FileMetadata confirmPresignedUpload(String objectKey, String originalFilename, String contentType,
			String sha256Hash, FilePurpose purpose, Long uploaderUserId) {
		if (objectKey == null || objectKey.isBlank()) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Thiếu mã đối tượng objectKey");
		}
		String expectedPrefix = purposePrefix(purpose) + "/";
		if (!objectKey.startsWith(expectedPrefix)) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mã đối tượng không khớp mục đích tải tệp");
		}

		String normalizedSha256 = validationPolicy.validateAndNormalizeSha256(sha256Hash);
		long actualSize = objectStorageClient.statObjectSize(objectKey);

		String sanitizedName;
		try {
			sanitizedName = validationPolicy.validateMetadataForPresign(originalFilename, contentType, actualSize,
					purpose);
			byte[] headerBytes = objectStorageClient.readObjectHeader(objectKey, MAGIC_HEADER_READ_BYTES);
			validationPolicy.validateMagicBytesHeader(sanitizedName, headerBytes);
		} catch (BusinessException ex) {
			log.warn("Uploaded object '{}' failed post-upload validation ({}); deleting from storage", objectKey,
					ex.getMessage());
			objectStorageClient.deleteObject(objectKey);
			throw ex;
		}

		String resolvedContentType = resolveContentType(contentType);
		User uploader = uploaderUserId != null ? userRepository.findById(uploaderUserId).orElse(null) : null;
		try {
			FileMetadata metadata = new FileMetadata(objectKey, objectStorageClient.getBucketName(), sanitizedName,
					resolvedContentType, actualSize, normalizedSha256, purpose, uploader);
			return fileMetadataRepository.saveAndFlush(metadata);
		} catch (RuntimeException ex) {
			log.error("Database metadata persistence failed for '{}'; executing compensating storage delete", objectKey,
					ex);
			objectStorageClient.deleteObject(objectKey);
			throw ex;
		}
	}

	/**
	 * Issues a short-lived MinIO presigned GET URL so clients download directly
	 * from object storage without consuming backend memory.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional(readOnly = true)
	public PresignedDownloadTicket createPresignedDownload(Long fileId) {
		FileMetadata metadata = fileMetadataRepository.findById(fileId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tệp yêu cầu"));
		String downloadUrl = objectStorageClient.generatePresignedGetUrl(metadata.getObjectKey(),
				metadata.getOriginalFilename(), PRESIGN_DOWNLOAD_EXPIRY_SECONDS);
		return new PresignedDownloadTicket(downloadUrl, metadata.getId(), metadata.getOriginalFilename(),
				metadata.getContentType(), metadata.getSizeBytes(), metadata.getSha256Hash(),
				PRESIGN_DOWNLOAD_EXPIRY_SECONDS);
	}

	@Override
	@Transactional(readOnly = true)
	public PresignedDownloadTicket createPresignedPreview(Long fileId) {
		FileMetadata metadata = fileMetadataRepository.findById(fileId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tệp yêu cầu"));
		String previewUrl = objectStorageClient.generatePresignedInlineGetUrl(metadata.getObjectKey(),
				metadata.getOriginalFilename(), metadata.getContentType(), PRESIGN_DOWNLOAD_EXPIRY_SECONDS);
		return new PresignedDownloadTicket(previewUrl, metadata.getId(), metadata.getOriginalFilename(),
				metadata.getContentType(), metadata.getSizeBytes(), metadata.getSha256Hash(),
				PRESIGN_DOWNLOAD_EXPIRY_SECONDS);
	}

	/**
	 * Deletes a file from both object storage and PostgreSQL after verifying owner
	 * or administrator authorization.
	 *
	 * @author @Sonsiunhan
	 */
	@Override
	@Transactional
	public void deleteFile(Long fileId, Long requesterUserId, boolean isAdmin) {
		FileMetadata metadata = fileMetadataRepository.findById(fileId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy tệp yêu cầu"));
		boolean isOwner = metadata.getUploadedBy() != null && metadata.getUploadedBy().getId().equals(requesterUserId);
		if (!isAdmin && !isOwner) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền xóa tệp này");
		}
		objectStorageClient.deleteObject(metadata.getObjectKey());
		fileMetadataRepository.delete(metadata);
	}

	@Override
	public boolean verifyIntegrity(byte[] content, String expectedSha256) {
		if (content == null || expectedSha256 == null) {
			return false;
		}
		return MessageDigest.isEqual(computeSha256Hex(content).getBytes(),
				expectedSha256.toLowerCase(Locale.ROOT).getBytes());
	}

	private byte[] readBytes(MultipartFile file) {
		try {
			return file.getBytes();
		} catch (IOException ex) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Không thể đọc dữ liệu tệp tải lên");
		}
	}

	private String computeSha256Hex(byte[] content) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(content));
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
		}
	}

	private String resolveContentType(String contentType) {
		return contentType != null && !contentType.isBlank() ? contentType : "application/octet-stream";
	}

	private String purposePrefix(FilePurpose purpose) {
		if (purpose == null) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Mục đích tải tệp không hợp lệ");
		}
		return purpose.name().toLowerCase(Locale.ROOT).replace('_', '-');
	}

	private String buildObjectKey(FilePurpose purpose, String sanitizedName) {
		String prefix = purposePrefix(purpose);
		String dateSegment = YEAR_MONTH_FMT.format(Instant.now());
		return prefix + "/" + dateSegment + "/" + UUID.randomUUID() + "_" + sanitizedName;
	}
}
