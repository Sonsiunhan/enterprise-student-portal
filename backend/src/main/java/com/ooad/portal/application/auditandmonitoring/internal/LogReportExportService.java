package com.ooad.portal.application.auditandmonitoring.internal;

import com.ooad.portal.application.auditandmonitoring.dto.request.AuditLogFilterRequest;
import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import com.ooad.portal.application.auditandmonitoring.dto.response.ExportResult;
import com.ooad.portal.application.auditandmonitoring.dto.response.ScheduledExportSummary;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.domain.systemmonitoring.AuditLog;
import com.ooad.portal.persistence.repository.systemmonitoring.AuditLogRepository;
import com.ooad.portal.services.filestorage.FileMetadata;
import com.ooad.portal.services.filestorage.FilePurpose;
import com.ooad.portal.services.filestorage.IFileStorage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates on-demand and 8-hour scheduled audit log reports in CSV (UTF-8 BOM,
 * formula-injection hardened) or XLSX (Apache POI) formats (UC07, UC08).
 *
 * @author @Sonsiunhan
 */
@Service
class LogReportExportService {

	private static final DateTimeFormatter FILE_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
			.withZone(ZoneOffset.UTC);
	private static final String[] HEADERS = {"ID", "Timestamp (UTC)", "Actor ID", "Actor Email", "Action",
			"Resource Type", "Resource ID", "Source IP", "Response Status", "Business Result", "Details"};

	private final AuditLogRepository auditLogRepository;
	private final SystemMonitoringService systemMonitoringService;
	private final IFileStorage fileStorage;
	private final MonitoringExportProperties exportProperties;

	LogReportExportService(AuditLogRepository auditLogRepository, SystemMonitoringService systemMonitoringService,
			IFileStorage fileStorage, MonitoringExportProperties exportProperties) {
		this.auditLogRepository = auditLogRepository;
		this.systemMonitoringService = systemMonitoringService;
		this.fileStorage = fileStorage;
		this.exportProperties = exportProperties;
	}

	/**
	 * Exports filtered audit log entries into CSV or XLSX binary content (UC08).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional(readOnly = true)
	ExportResult exportAuditLogs(AuditLogFilterRequest filter, ExportFormat requestedFormat) {
		systemMonitoringService.validateTimeRange(filter);
		ExportFormat format = requestedFormat != null ? requestedFormat : ExportFormat.CSV;
		int maxRows = Math.max(1, exportProperties.maxRows());
		List<AuditLog> entries = auditLogRepository.findAll(systemMonitoringService.buildAuditLogSpecification(filter),
				PageRequest.of(0, maxRows, Sort.by(Sort.Direction.DESC, "timestamp"))).getContent();

		Instant now = Instant.now();
		String fileName = "audit-logs-" + FILE_TIMESTAMP_FORMAT.format(now) + "." + format.getFileExtension();
		byte[] bytes = switch (format) {
			case CSV -> buildCsvBytes(entries);
			case XLSX -> buildXlsxBytes(entries);
		};
		return new ExportResult(fileName, format.getContentType(), format, entries.size(), now, bytes);
	}

	/**
	 * Runs the periodic 8-hour automatic log export and archives the generated
	 * report into object storage under {@link FilePurpose#LOG_EXPORT} (UC07).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	ScheduledExportSummary runScheduledLogExport() {
		Instant windowEnd = Instant.now();
		Instant windowStart = windowEnd.minusMillis(Math.max(1000L, exportProperties.intervalMs()));
		ExportFormat format = exportProperties.format() != null ? exportProperties.format() : ExportFormat.CSV;
		ExportResult exportResult = exportAuditLogs(AuditLogFilterRequest.between(windowStart, windowEnd), format);

		InMemoryMultipartFile multipartFile = new InMemoryMultipartFile("file", exportResult.fileName(),
				exportResult.contentType(), exportResult.content());
		FileMetadata stored = fileStorage.uploadFile(multipartFile, FilePurpose.LOG_EXPORT, null);
		return new ScheduledExportSummary(stored.getId(), exportResult.fileName(), exportResult.format(),
				exportResult.recordCount(), windowStart, windowEnd, exportResult.generatedAt());
	}

	private byte[] buildCsvBytes(List<AuditLog> entries) {
		StringBuilder sb = new StringBuilder();
		// UTF-8 BOM for proper Vietnamese rendering in Microsoft Excel
		sb.append('\uFEFF');
		for (int i = 0; i < HEADERS.length; i++) {
			if (i > 0) {
				sb.append(',');
			}
			sb.append(escapeCsvCell(HEADERS[i]));
		}
		sb.append("\r\n");

		for (AuditLog entry : entries) {
			User actor = entry.getActor();
			String[] cols = {entry.getId() != null ? entry.getId().toString() : "",
					entry.getTimestamp() != null ? entry.getTimestamp().toString() : "",
					actor != null && actor.getId() != null ? actor.getId().toString() : "",
					actor != null && actor.getEmail() != null ? actor.getEmail() : "", nullToEmpty(entry.getAction()),
					nullToEmpty(entry.getResourceType()), nullToEmpty(entry.getResourceId()),
					nullToEmpty(entry.getSourceIp()), Integer.toString(entry.getResponseStatus()),
					nullToEmpty(entry.getBusinessResult()), nullToEmpty(entry.getDetails())};
			for (int i = 0; i < cols.length; i++) {
				if (i > 0) {
					sb.append(',');
				}
				sb.append(escapeCsvCell(cols[i]));
			}
			sb.append("\r\n");
		}
		return sb.toString().getBytes(StandardCharsets.UTF_8);
	}

	private byte[] buildXlsxBytes(List<AuditLog> entries) {
		try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			Sheet sheet = workbook.createSheet("Audit Logs");
			CellStyle headerStyle = workbook.createCellStyle();
			Font headerFont = workbook.createFont();
			headerFont.setBold(true);
			headerStyle.setFont(headerFont);

			Row headerRow = sheet.createRow(0);
			for (int i = 0; i < HEADERS.length; i++) {
				Cell cell = headerRow.createCell(i);
				cell.setCellValue(HEADERS[i]);
				cell.setCellStyle(headerStyle);
			}

			int rowIndex = 1;
			for (AuditLog entry : entries) {
				Row row = sheet.createRow(rowIndex++);
				User actor = entry.getActor();
				row.createCell(0).setCellValue(entry.getId() != null ? entry.getId().toString() : "");
				row.createCell(1).setCellValue(entry.getTimestamp() != null ? entry.getTimestamp().toString() : "");
				row.createCell(2).setCellValue(actor != null && actor.getId() != null ? actor.getId().toString() : "");
				row.createCell(3).setCellValue(actor != null && actor.getEmail() != null ? actor.getEmail() : "");
				row.createCell(4).setCellValue(nullToEmpty(entry.getAction()));
				row.createCell(5).setCellValue(nullToEmpty(entry.getResourceType()));
				row.createCell(6).setCellValue(nullToEmpty(entry.getResourceId()));
				row.createCell(7).setCellValue(nullToEmpty(entry.getSourceIp()));
				row.createCell(8).setCellValue(entry.getResponseStatus());
				row.createCell(9).setCellValue(nullToEmpty(entry.getBusinessResult()));
				row.createCell(10).setCellValue(nullToEmpty(entry.getDetails()));
			}

			for (int i = 0; i < HEADERS.length; i++) {
				sheet.setColumnWidth(i, 20 * 256);
			}
			workbook.write(out);
			return out.toByteArray();
		} catch (IOException ex) {
			throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Không thể tạo tệp báo cáo XLSX");
		}
	}

	private String escapeCsvCell(String raw) {
		String value = raw == null ? "" : raw;
		// Mitigate CSV/Excel formula injection
		if (!value.isEmpty()) {
			char first = value.charAt(0);
			if (first == '=' || first == '+' || first == '-' || first == '@') {
				value = "'" + value;
			}
		}
		boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n")
				|| value.contains("\r");
		if (!needsQuotes) {
			return value;
		}
		return "\"" + value.replace("\"", "\"\"") + "\"";
	}

	private String nullToEmpty(String value) {
		return value == null ? "" : value;
	}
}
