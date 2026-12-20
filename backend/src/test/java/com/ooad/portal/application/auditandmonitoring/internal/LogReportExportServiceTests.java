package com.ooad.portal.application.auditandmonitoring.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ooad.portal.application.auditandmonitoring.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import com.ooad.portal.application.auditandmonitoring.dto.response.ExportResult;
import com.ooad.portal.application.auditandmonitoring.dto.response.ScheduledExportSummary;
import com.ooad.portal.domain.systemmonitoring.AuditLog;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.persistence.repository.systemmonitoring.IncidentRecordRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.filestorage.IFileStorage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.multipart.MultipartFile;

/**
 * Unit tests for {@link LogReportExportService} covering CSV formula-injection
 * hardening, Apache POI XLSX output, and 8-hour scheduled export archiving
 * (SON-14, UC07, UC08).
 *
 * @author @Sonsiunhan
 */
class LogReportExportServiceTests {

	private AuditLogRepository auditLogRepository;
	private IFileStorage fileStorage;
	private LogReportExportService exportService;

	@BeforeEach
	void setUp() {
		auditLogRepository = mock(AuditLogRepository.class);
		IncidentRecordRepository incidentRecordRepository = mock(IncidentRecordRepository.class);
		UserRepository userRepository = mock(UserRepository.class);
		fileStorage = mock(IFileStorage.class);

		SystemMonitoringService monitoringService = new SystemMonitoringService(auditLogRepository,
				incidentRecordRepository, userRepository);
		MonitoringExportProperties properties = new MonitoringExportProperties(true, 28_800_000L, ExportFormat.CSV,
				50_000);
		exportService = new LogReportExportService(auditLogRepository, monitoringService, fileStorage, properties);
	}

	@Test
	@SuppressWarnings("unchecked")
	void exportCsvIncludesUtf8BomAndMitigatesFormulaInjection() {
		AuditLog entry = new AuditLog(Instant.parse("2026-12-20T10:00:00Z"), null, "AUTH_LOGIN", "AUTH", "1",
				"127.0.0.1", 401, "DENIED", "=CMD('calc')");
		when(auditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(entry)));

		ExportResult result = exportService
				.exportAuditLogs(new AuditLogFilterRequest(null, null, null, null, null, null, null), ExportFormat.CSV);

		assertThat(result.format()).isEqualTo(ExportFormat.CSV);
		assertThat(result.fileName()).endsWith(".csv");
		assertThat(result.recordCount()).isEqualTo(1);
		String csv = new String(result.content(), StandardCharsets.UTF_8);
		assertThat(csv).startsWith("\uFEFFID,Timestamp (UTC),");
		assertThat(csv).contains("AUTH_LOGIN");
		assertThat(csv).contains("'=CMD('calc')");
	}

	@Test
	@SuppressWarnings("unchecked")
	void exportXlsxProducesReadableWorkbook() throws Exception {
		AuditLog entry = new AuditLog(Instant.parse("2026-12-20T10:15:00Z"), null, "RBAC_CHANGE", "RBAC", "2",
				"10.0.0.5", 200, "SUCCESS", "PUT /api/v1/admin/roles/2");
		when(auditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(entry)));

		ExportResult result = exportService.exportAuditLogs(null, ExportFormat.XLSX);

		assertThat(result.format()).isEqualTo(ExportFormat.XLSX);
		assertThat(result.fileName()).endsWith(".xlsx");
		assertThat(result.recordCount()).isEqualTo(1);

		try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result.content()))) {
			Sheet sheet = workbook.getSheet("Audit Logs");
			assertThat(sheet).isNotNull();
			assertThat(sheet.getRow(0).getCell(4).getStringCellValue()).isEqualTo("Action");
			assertThat(sheet.getRow(1).getCell(4).getStringCellValue()).isEqualTo("RBAC_CHANGE");
			assertThat((int) sheet.getRow(1).getCell(8).getNumericCellValue()).isEqualTo(200);
			assertThat(sheet.getRow(1).getCell(9).getStringCellValue()).isEqualTo("SUCCESS");
		}
	}

	@Test
	@SuppressWarnings("unchecked")
	void runScheduledLogExportArchivesReportUnderLogExportPurpose() {
		AuditLog entry = new AuditLog(Instant.now(), null, "TASK_ASSIGNMENT", "ASSIGNMENT", "7", "192.168.1.10", 201,
				"SUCCESS", "POST /api/v1/lecturer/assignments");
		when(auditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
				.thenReturn(new PageImpl<>(List.of(entry)));
		FileMetadata stored = new FileMetadata("portal-test-files", "log_export/2026/12/audit.csv", "audit.csv",
				"text/csv", 128L, "a".repeat(64), FilePurpose.LOG_EXPORT, null);
		when(fileStorage.uploadFile(any(MultipartFile.class), eq(FilePurpose.LOG_EXPORT), isNull())).thenReturn(stored);

		ScheduledExportSummary summary = exportService.runScheduledLogExport();

		assertThat(summary.format()).isEqualTo(ExportFormat.CSV);
		assertThat(summary.recordCount()).isEqualTo(1);
		assertThat(summary.fileName()).endsWith(".csv");
		verify(fileStorage).uploadFile(any(MultipartFile.class), eq(FilePurpose.LOG_EXPORT), isNull());
	}
}
