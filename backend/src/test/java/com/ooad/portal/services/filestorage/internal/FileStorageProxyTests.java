package com.ooad.portal.services.filestorage.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.services.FileMetadataRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.filestorage.internal.storage.InMemoryObjectStorageClient;
import com.ooad.portal.services.filestorage.internal.storage.MinioProperties;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Unit tests verifying {@link FileStorageProxy} SHA-256 hashing, compensating
 * storage deletion, integrity failure detection, and delete authorization.
 *
 * @author @Sonsiunhan
 */
@ExtendWith(MockitoExtension.class)
class FileStorageProxyTests {

	private static final byte[] PDF_BYTES = "%PDF-1.7 valid content".getBytes(StandardCharsets.US_ASCII);

	@Mock
	private FileMetadataRepository fileMetadataRepository;

	@Mock
	private UserRepository userRepository;

	private InMemoryObjectStorageClient storageClient;
	private FileStorageProxy proxy;

	@BeforeEach
	void setUp() {
		storageClient = new InMemoryObjectStorageClient(
				new MinioProperties("http://localhost:9000", "ak", "sk", "portal-test"));
		proxy = new FileStorageProxy(storageClient, fileMetadataRepository, userRepository, new FileValidationPolicy());
	}

	@Test
	void uploadComputesSha256AndStoresObject() {
		MockMultipartFile multipart = new MockMultipartFile("file", "license.pdf", "application/pdf", PDF_BYTES);
		when(fileMetadataRepository.saveAndFlush(any(FileMetadata.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		FileMetadata saved = proxy.uploadFile(multipart, FilePurpose.ENTERPRISE_PROOF, null);

		assertThat(saved.getSha256Hash()).hasSize(64);
		assertThat(storageClient.exists(saved.getObjectKey())).isTrue();
		assertThat(proxy.verifyIntegrity(PDF_BYTES, saved.getSha256Hash())).isTrue();
	}

	@Test
	void uploadCompensatesByDeletingObjectWhenDbPersistenceFails() {
		MockMultipartFile multipart = new MockMultipartFile("file", "license.pdf", "application/pdf", PDF_BYTES);
		ArgumentCaptor<FileMetadata> captor = ArgumentCaptor.forClass(FileMetadata.class);
		when(fileMetadataRepository.saveAndFlush(captor.capture()))
				.thenThrow(new DataAccessResourceFailureException("DB down"));

		assertThatThrownBy(() -> proxy.uploadFile(multipart, FilePurpose.ENTERPRISE_PROOF, null))
				.isInstanceOf(DataAccessResourceFailureException.class);

		String attemptedKey = captor.getValue().getObjectKey();
		assertThat(storageClient.exists(attemptedKey)).isFalse();
	}

	@Test
	void downloadRejectsCorruptedBytesWithMismatchedSha256() {
		FileMetadata metadata = new FileMetadata("enterprise-proof/2026/corrupt.pdf", "portal-test", "corrupt.pdf",
				"application/pdf", PDF_BYTES.length, "0".repeat(64), FilePurpose.ENTERPRISE_PROOF, null);
		storageClient.putObject(metadata.getObjectKey(), PDF_BYTES, "application/pdf");
		when(fileMetadataRepository.findById(99L)).thenReturn(Optional.of(metadata));

		assertThatThrownBy(() -> proxy.downloadFile(99L)).isInstanceOf(BusinessException.class)
				.extracting(ex -> ((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.INTERNAL_ERROR);
	}

	@Test
	void deleteBlocksNonOwnerNonAdminUser() {
		FileMetadata metadata = new FileMetadata("submission/2026/file.pdf", "portal-test", "file.pdf",
				"application/pdf", PDF_BYTES.length, "a".repeat(64), FilePurpose.SUBMISSION, null);
		when(fileMetadataRepository.findById(5L)).thenReturn(Optional.of(metadata));

		assertThatThrownBy(() -> proxy.deleteFile(5L, 123L, false)).isInstanceOf(BusinessException.class)
				.extracting(ex -> ((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
	}
}
