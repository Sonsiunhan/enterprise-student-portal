package com.ooad.portal.services.filestorage.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.services.filestorage.FilePurpose;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying purpose-specific file validation rules (P1-02).
 *
 * @author @Sonsiunhan
 */
class FileValidationPolicyTests {

	private final FileValidationPolicy policy = new FileValidationPolicy();

	private static final byte[] PDF_BYTES = "%PDF-1.7 sample".getBytes(StandardCharsets.US_ASCII);
	private static final byte[] PNG_BYTES = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A};
	private static final byte[] ZIP_BYTES = new byte[]{'P', 'K', 0x03, 0x04, 0x14, 0x00};

	@Test
	void acceptsValidEnterpriseProofFormatsAndRejectsZip() {
		assertThat(policy.validateAndSanitize("../folder/license.pdf", "application/pdf", PDF_BYTES,
				FilePurpose.ENTERPRISE_PROOF)).isEqualTo("license.pdf");
		assertThat(policy.validateAndSanitize("logo.png", "image/png", PNG_BYTES, FilePurpose.ENTERPRISE_PROOF))
				.isEqualTo("logo.png");

		assertThatThrownBy(() -> policy.validateAndSanitize("archive.zip", "application/zip", ZIP_BYTES,
				FilePurpose.ENTERPRISE_PROOF)).isInstanceOf(BusinessException.class)
				.extracting(ex -> ((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void acceptsValidSubmissionFormatsAndRejectsImage() {
		assertThat(policy.validateAndSanitize("deliverable.zip", "application/zip", ZIP_BYTES, FilePurpose.SUBMISSION))
				.isEqualTo("deliverable.zip");
		assertThat(policy.validateAndSanitize("report.docx",
				"application/vnd.openxmlformats-officedocument.wordprocessingml.document", ZIP_BYTES,
				FilePurpose.SUBMISSION)).isEqualTo("report.docx");

		assertThatThrownBy(
				() -> policy.validateAndSanitize("screenshot.png", "image/png", PNG_BYTES, FilePurpose.SUBMISSION))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void rejectsSpoofedExtensionWithMismatchedMagicBytes() {
		byte[] plainText = "not actually a pdf".getBytes(StandardCharsets.UTF_8);

		assertThatThrownBy(() -> policy.validateAndSanitize("fake.pdf", "application/pdf", plainText,
				FilePurpose.ENTERPRISE_PROOF)).isInstanceOf(BusinessException.class)
				.extracting(ex -> ((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
	}

	@Test
	void rejectsFileExceeding50MbLimit() {
		byte[] oversized = new byte[(int) FileValidationPolicy.MAX_FILE_SIZE_BYTES + 1];
		oversized[0] = '%';
		oversized[1] = 'P';
		oversized[2] = 'D';
		oversized[3] = 'F';

		assertThatThrownBy(
				() -> policy.validateAndSanitize("huge.pdf", "application/pdf", oversized, FilePurpose.SUBMISSION))
				.isInstanceOf(BusinessException.class).extracting(ex -> ((BusinessException) ex).getErrorCode())
				.isEqualTo(ErrorCode.PAYLOAD_TOO_LARGE);
	}
}
