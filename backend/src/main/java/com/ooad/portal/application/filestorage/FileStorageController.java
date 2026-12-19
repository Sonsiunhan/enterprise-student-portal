package com.ooad.portal.application.filestorage;

import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.filestorage.FileStream;
import com.ooad.portal.services.filestorage.IFileStorage;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST endpoints for uploading, downloading, and deleting stored files via
 * {@link IFileStorage} (SON-06, UC02, UC17).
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
	 * Uploads a file for a declared {@link FilePurpose}. Anonymous uploads are
	 * restricted strictly to {@code ENTERPRISE_PROOF} for UC02 registration.
	 *
	 * @author @Sonsiunhan
	 */
	@PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<FileMetadataResponse>> upload(@RequestParam("file") MultipartFile file,
			@RequestParam("purpose") FilePurpose purpose, @AuthenticationPrincipal PortalUserPrincipal principal) {
		if (principal == null && purpose != FilePurpose.ENTERPRISE_PROOF) {
			throw new BusinessException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tải tệp lên");
		}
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
}
