package com.ooad.portal.application.filestorage;

import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.filestorage.FileStream;
import com.ooad.portal.services.filestorage.IFileStorage;
import com.ooad.portal.services.filestorage.PresignedDownloadTicket;
import com.ooad.portal.services.filestorage.PresignedUploadTicket;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST endpoints for direct-to-MinIO Presigned URLs (primary zero-RAM flow) and
 * fallback proxy upload/download/delete via {@link IFileStorage} (SON-06, UC02,
 * UC17).
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1/files")
public class FileStorageController {

	private final IFileStorage fileStorage;

	public FileStorageController(IFileStorage fileStorage) {
		this.fileStorage = fileStorage;
	}

	/**
	 * Issues a short-lived MinIO presigned PUT URL so browsers upload directly to
	 * MinIO without routing file bytes through backend JVM memory. Anonymous access
	 * is restricted strictly to {@code ENTERPRISE_PROOF} for UC02.
	 *
	 * @author @Sonsiunhan
	 */
	@PostMapping("/presign-upload")
	public ResponseEntity<ApiResponse<PresignedUploadTicket>> presignUpload(
			@Valid @RequestBody PresignUploadRequest request, @AuthenticationPrincipal PortalUserPrincipal principal) {
		enforceUploadAccess(principal, request.purpose());
		PresignedUploadTicket ticket = fileStorage.createPresignedUpload(request.originalFilename(),
				request.contentType(), request.sizeBytes(), request.purpose());
		return ResponseEntity.ok(ApiResponse.ok("Tạo liên kết tải tệp lên thành công", ticket));
	}

	/**
	 * Confirms a completed direct-to-MinIO upload after verifying real size and
	 * 16-byte magic header, then persists {@link FileMetadata}.
	 *
	 * @author @Sonsiunhan
	 */
	@PostMapping("/confirm-upload")
	public ResponseEntity<ApiResponse<FileMetadataResponse>> confirmUpload(
			@Valid @RequestBody ConfirmUploadRequest request, @AuthenticationPrincipal PortalUserPrincipal principal) {
		enforceUploadAccess(principal, request.purpose());
		Long uploaderId = principal != null ? principal.userId() : null;
		FileMetadata saved = fileStorage.confirmPresignedUpload(request.objectKey(), request.originalFilename(),
				request.contentType(), request.sha256Hash(), request.purpose(), uploaderId);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Xác nhận tải tệp lên thành công", FileMetadataResponse.from(saved)));
	}

	/**
	 * Issues a short-lived MinIO presigned GET URL for direct-from-MinIO downloads.
	 *
	 * @author @Sonsiunhan
	 */
	@GetMapping("/{id}/download-url")
	public ResponseEntity<ApiResponse<PresignedDownloadTicket>> getDownloadUrl(@PathVariable Long id) {
		PresignedDownloadTicket ticket = fileStorage.createPresignedDownload(id);
		return ResponseEntity.ok(ApiResponse.ok("Tạo liên kết tải tệp xuống thành công", ticket));
	}

	/**
	 * Fallback proxy upload endpoint for small files, automated tests, and Swagger
	 * convenience. Anonymous uploads remain restricted to {@code ENTERPRISE_PROOF}.
	 *
	 * @author @Sonsiunhan
	 */
	@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<FileMetadataResponse>> upload(@RequestParam("file") MultipartFile file,
			@RequestParam("purpose") FilePurpose purpose, @AuthenticationPrincipal PortalUserPrincipal principal) {
		enforceUploadAccess(principal, purpose);
		Long uploaderId = principal != null ? principal.userId() : null;
		FileMetadata saved = fileStorage.uploadFile(file, purpose, uploaderId);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Tải tệp lên thành công", FileMetadataResponse.from(saved)));
	}

	@GetMapping("/{id}/download")
	public ResponseEntity<Resource> download(@PathVariable Long id) {
		FileStream stream = fileStorage.downloadFile(id);
		FileMetadata metadata = stream.metadata();
		byte[] bytes = stream.content();

		ContentDisposition disposition = ContentDisposition.attachment()
				.filename(metadata.getOriginalFilename(), StandardCharsets.UTF_8).build();

		return ResponseEntity.ok().contentType(MediaType.parseMediaType(metadata.getContentType()))
				.contentLength(bytes.length).header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
				.header("X-Content-SHA256", metadata.getSha256Hash()).body(new ByteArrayResource(bytes));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id,
			@AuthenticationPrincipal PortalUserPrincipal principal) {
		boolean isAdmin = "ADMIN".equals(principal.roleCode());
		fileStorage.deleteFile(id, principal.userId(), isAdmin);
		return ResponseEntity.ok(ApiResponse.ok("Đã xóa tệp thành công", null));
	}

	private void enforceUploadAccess(PortalUserPrincipal principal, FilePurpose purpose) {
		if (principal == null && purpose != FilePurpose.ENTERPRISE_PROOF) {
			throw new BusinessException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tải tệp lên");
		}
	}
}
