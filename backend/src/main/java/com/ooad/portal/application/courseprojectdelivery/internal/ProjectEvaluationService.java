package com.ooad.portal.application.courseprojectdelivery.internal;

import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import com.ooad.portal.application.auditandmonitoring.dto.response.ExportResult;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ExtendMilestoneDeadlineRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentMilestoneResponse;
import com.ooad.portal.common.exception.BusinessException;
import com.ooad.portal.common.exception.ErrorCode;
import com.ooad.portal.domain.accountmanagement.Student;
import com.ooad.portal.domain.classandgroup.Assignment;
import com.ooad.portal.domain.classandgroup.AssignmentMilestone;
import com.ooad.portal.domain.classandgroup.AssignmentStatus;
import com.ooad.portal.domain.classandgroup.CourseClass;
import com.ooad.portal.domain.classandgroup.GroupStatus;
import com.ooad.portal.domain.classandgroup.StudentGroup;
import com.ooad.portal.domain.classandgroup.StudentGroupMember;
import com.ooad.portal.domain.evaluation.AcademicEvaluation;
import com.ooad.portal.domain.evaluation.EnterpriseAcceptance;
import com.ooad.portal.domain.projectexecution.Submission;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentMilestoneRepository;
import com.ooad.portal.persistence.repository.classandgroup.AssignmentRepository;
import com.ooad.portal.persistence.repository.classandgroup.CourseClassRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupMemberRepository;
import com.ooad.portal.persistence.repository.classandgroup.StudentGroupRepository;
import com.ooad.portal.persistence.repository.evaluation.AcademicEvaluationRepository;
import com.ooad.portal.persistence.repository.evaluation.EnterpriseAcceptanceRepository;
import com.ooad.portal.persistence.repository.projectexecution.SubmissionRepository;
import com.ooad.portal.services.notification.INotificationService;
import com.ooad.portal.services.notification.NotificationChannel;
import com.ooad.portal.services.notification.NotificationCommand;
import com.ooad.portal.services.notification.NotificationEventType;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Internal application service handling class-specific milestone deadline
 * extensions (isolated from enterprise templates and other classes) and
 * CSV/XLSX assignment grade summary exports (UC14, P1-06).
 *
 * @author @Sonsiunhan
 */
@Service
class ProjectEvaluationService {

	private static final DateTimeFormatter FILE_TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
			.withZone(ZoneOffset.UTC);

	private final AssignmentRepository assignmentRepository;
	private final AssignmentMilestoneRepository assignmentMilestoneRepository;
	private final CourseClassRepository courseClassRepository;
	private final StudentGroupRepository studentGroupRepository;
	private final StudentGroupMemberRepository studentGroupMemberRepository;
	private final SubmissionRepository submissionRepository;
	private final AcademicEvaluationRepository academicEvaluationRepository;
	private final EnterpriseAcceptanceRepository enterpriseAcceptanceRepository;
	private final INotificationService notificationService;

	ProjectEvaluationService(AssignmentRepository assignmentRepository,
			AssignmentMilestoneRepository assignmentMilestoneRepository, CourseClassRepository courseClassRepository,
			StudentGroupRepository studentGroupRepository, StudentGroupMemberRepository studentGroupMemberRepository,
			SubmissionRepository submissionRepository, AcademicEvaluationRepository academicEvaluationRepository,
			EnterpriseAcceptanceRepository enterpriseAcceptanceRepository, INotificationService notificationService) {
		this.assignmentRepository = assignmentRepository;
		this.assignmentMilestoneRepository = assignmentMilestoneRepository;
		this.courseClassRepository = courseClassRepository;
		this.studentGroupRepository = studentGroupRepository;
		this.studentGroupMemberRepository = studentGroupMemberRepository;
		this.submissionRepository = submissionRepository;
		this.academicEvaluationRepository = academicEvaluationRepository;
		this.enterpriseAcceptanceRepository = enterpriseAcceptanceRepository;
		this.notificationService = notificationService;
	}

	/**
	 * Extends the deadline on a single class-specific {@link AssignmentMilestone}
	 * and notifies enrolled students (UC14, P1-06).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional
	AssignmentMilestoneResponse extendDeadline(Long lecturerUserId, Long milestoneId,
			ExtendMilestoneDeadlineRequest request) {
		AssignmentMilestone milestone = assignmentMilestoneRepository.findWithAssignmentDetailsById(milestoneId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy mốc bài tập lớp"));

		Assignment assignment = milestone.getAssignment();
		Long ownerLecturerId = assignment.getCourseClass().getLecturer().getUserId();
		if (!Objects.equals(ownerLecturerId, lecturerUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN,
					"Bạn không phải giảng viên phụ trách lớp học phần của mốc này");
		}
		if (assignment.getStatus() != AssignmentStatus.ACTIVE) {
			throw new BusinessException(ErrorCode.BAD_REQUEST, "Chỉ có thể gia hạn mốc cho bài tập đang hoạt động");
		}

		Instant now = Instant.now();
		Instant newDueAt = request.newDueAt();
		if (newDueAt == null || !newDueAt.isAfter(now) || !newDueAt.isAfter(milestone.getDueAt())) {
			throw new BusinessException(ErrorCode.BAD_REQUEST,
					"Thời hạn mới phải lớn hơn thời hạn hiện tại và nằm trong tương lai");
		}

		milestone.extendDeadline(newDueAt);
		AssignmentMilestone saved = assignmentMilestoneRepository.save(milestone);

		notifyClassStudentsDeadlineExtended(assignment.getCourseClass().getId(), assignment.getTitle(), saved,
				request.reason());
		return AssignmentMilestoneResponse.from(saved);
	}

	/**
	 * Aggregates latest milestone submissions, academic grades, and enterprise
	 * acceptances for all active groups in an assignment and renders CSV or XLSX
	 * binary content (UC14).
	 *
	 * @author @Sonsiunhan
	 */
	@Transactional(readOnly = true)
	ExportResult exportGrades(Long lecturerUserId, Long assignmentId, ExportFormat requestedFormat) {
		Assignment assignment = assignmentRepository.findById(assignmentId)
				.orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy bài tập yêu cầu"));

		Long ownerLecturerId = assignment.getCourseClass().getLecturer().getUserId();
		if (!Objects.equals(ownerLecturerId, lecturerUserId)) {
			throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền xuất bảng điểm của lớp học phần khác");
		}

		ExportFormat format = requestedFormat != null ? requestedFormat : ExportFormat.CSV;
		List<AssignmentMilestone> milestones = assignmentMilestoneRepository
				.findByAssignmentIdOrderByOrderIndexAsc(assignmentId);
		List<StudentGroup> activeGroups = studentGroupRepository.findByAssignmentIdOrderByNameAsc(assignmentId).stream()
				.filter(g -> g.getStatus() != GroupStatus.DISBANDED).toList();

		Map<GroupMilestoneKey, Submission> latestSubmissionMap = new HashMap<>();
		for (Submission sub : submissionRepository
				.findByAssignmentMilestoneAssignmentIdOrderByVersionNumberDesc(assignmentId)) {
			GroupMilestoneKey key = new GroupMilestoneKey(sub.getGroup().getId(), sub.getAssignmentMilestone().getId());
			latestSubmissionMap.putIfAbsent(key, sub);
		}

		Map<Long, AcademicEvaluation> evaluationBySubmissionId = new HashMap<>();
		for (AcademicEvaluation eval : academicEvaluationRepository
				.findBySubmissionAssignmentMilestoneAssignmentId(assignmentId)) {
			evaluationBySubmissionId.put(eval.getSubmission().getId(), eval);
		}

		Map<Long, EnterpriseAcceptance> acceptanceBySubmissionId = new HashMap<>();
		for (EnterpriseAcceptance acc : enterpriseAcceptanceRepository
				.findBySubmissionAssignmentMilestoneAssignmentId(assignmentId)) {
			acceptanceBySubmissionId.put(acc.getSubmission().getId(), acc);
		}

		List<String> headers = buildHeaders(milestones);
		List<List<String>> rows = new ArrayList<>();
		for (StudentGroup group : activeGroups) {
			rows.add(buildGroupRow(group, milestones, latestSubmissionMap, evaluationBySubmissionId,
					acceptanceBySubmissionId));
		}

		Instant now = Instant.now();
		String fileName = "grades-assignment-" + assignmentId + "-" + FILE_TIMESTAMP_FORMAT.format(now) + "."
				+ format.getFileExtension();
		byte[] bytes = switch (format) {
			case CSV -> buildCsvBytes(headers, rows);
			case XLSX -> buildXlsxBytes(headers, rows);
		};
		return new ExportResult(fileName, format.getContentType(), format, rows.size(), now, bytes);
	}

	private void notifyClassStudentsDeadlineExtended(Long courseClassId, String assignmentTitle,
			AssignmentMilestone milestone, String reason) {
		CourseClass courseClass = courseClassRepository.findWithStudentsById(courseClassId).orElse(null);
		if (courseClass == null || courseClass.getStudents().isEmpty()) {
			return;
		}
		String noteSuffix = (reason != null && !reason.isBlank()) ? " Lý do: " + reason.trim() : "";
		String body = "Mốc '" + milestone.getTitle() + "' của bài tập '" + assignmentTitle + "' đã được gia hạn đến "
				+ milestone.getDueAt() + "." + noteSuffix;
		for (Student student : courseClass.getStudents()) {
			if (student.getUser() != null && student.getUser().getId() != null) {
				notificationService.send(new NotificationCommand(student.getUser().getId(),
						student.getUser().getEmail(), NotificationEventType.DEADLINE_EXTENDED,
						NotificationChannel.IN_APP, "Gia hạn thời hạn nộp bài: " + milestone.getTitle(), body,
						"ASSIGNMENT_MILESTONE", milestone.getId()));
			}
		}
	}

	private List<String> buildHeaders(List<AssignmentMilestone> milestones) {
		List<String> headers = new ArrayList<>();
		headers.add("Group ID");
		headers.add("Group Name");
		headers.add("Group Status");
		headers.add("Leader Code");
		headers.add("Leader Name");
		headers.add("Members");
		for (AssignmentMilestone milestone : milestones) {
			String prefix = "M" + milestone.getOrderIndex() + " (" + milestone.getTitle() + ")";
			headers.add(prefix + " - Score");
			headers.add(prefix + " - Publish Status");
			headers.add(prefix + " - Enterprise Acceptance");
		}
		headers.add("Average Score");
		return headers;
	}

	private List<String> buildGroupRow(StudentGroup group, List<AssignmentMilestone> milestones,
			Map<GroupMilestoneKey, Submission> latestSubmissionMap,
			Map<Long, AcademicEvaluation> evaluationBySubmissionId,
			Map<Long, EnterpriseAcceptance> acceptanceBySubmissionId) {
		List<String> row = new ArrayList<>();
		row.add(group.getId() != null ? group.getId().toString() : "");
		row.add(nullToEmpty(group.getName()));
		row.add(group.getStatus() != null ? group.getStatus().name() : "");
		row.add(group.getLeader() != null ? nullToEmpty(group.getLeader().getStudentCode()) : "");
		row.add(group.getLeader() != null && group.getLeader().getUser() != null
				? nullToEmpty(group.getLeader().getUser().getFullName())
				: "");

		List<StudentGroupMember> members = group.getId() != null
				? studentGroupMemberRepository.findWithStudentByGroupIdOrderByJoinedAtAsc(group.getId())
				: List.of();
		String membersSummary = members.stream().map(m -> {
			Student s = m.getStudent();
			String code = s != null ? nullToEmpty(s.getStudentCode()) : "";
			String name = s != null && s.getUser() != null ? nullToEmpty(s.getUser().getFullName()) : "";
			return code + " - " + name;
		}).collect(Collectors.joining("; "));
		row.add(membersSummary);

		BigDecimal scoreSum = BigDecimal.ZERO;
		int gradedCount = 0;

		for (AssignmentMilestone milestone : milestones) {
			Submission latest = latestSubmissionMap.get(new GroupMilestoneKey(group.getId(), milestone.getId()));
			if (latest == null) {
				row.add("Chưa nộp");
				row.add("N/A");
				row.add("N/A");
				continue;
			}
			AcademicEvaluation eval = evaluationBySubmissionId.get(latest.getId());
			if (eval != null) {
				row.add(eval.getScore().setScale(2, RoundingMode.HALF_UP).toPlainString());
				row.add(eval.isPublished() ? "Published" : "Draft");
				scoreSum = scoreSum.add(eval.getScore());
				gradedCount++;
			} else {
				row.add("Chưa chấm");
				row.add("N/A");
			}
			EnterpriseAcceptance acceptance = acceptanceBySubmissionId.get(latest.getId());
			row.add(acceptance != null ? acceptance.getStatus().name() : "N/A");
		}

		String avg = gradedCount > 0
				? scoreSum.divide(BigDecimal.valueOf(gradedCount), 2, RoundingMode.HALF_UP).toPlainString()
				: "";
		row.add(avg);
		return row;
	}

	private byte[] buildCsvBytes(List<String> headers, List<List<String>> rows) {
		StringBuilder sb = new StringBuilder();
		sb.append('\uFEFF');
		appendCsvRow(sb, headers);
		for (List<String> row : rows) {
			appendCsvRow(sb, row);
		}
		return sb.toString().getBytes(StandardCharsets.UTF_8);
	}

	private void appendCsvRow(StringBuilder sb, List<String> cells) {
		for (int i = 0; i < cells.size(); i++) {
			if (i > 0) {
				sb.append(',');
			}
			sb.append(escapeCsvCell(cells.get(i)));
		}
		sb.append("\r\n");
	}

	private byte[] buildXlsxBytes(List<String> headers, List<List<String>> rows) {
		try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			Sheet sheet = workbook.createSheet("Grade Summary");
			CellStyle headerStyle = workbook.createCellStyle();
			Font headerFont = workbook.createFont();
			headerFont.setBold(true);
			headerStyle.setFont(headerFont);

			Row headerRow = sheet.createRow(0);
			for (int i = 0; i < headers.size(); i++) {
				Cell cell = headerRow.createCell(i);
				cell.setCellValue(headers.get(i));
				cell.setCellStyle(headerStyle);
			}

			int rowIndex = 1;
			for (List<String> dataRow : rows) {
				Row row = sheet.createRow(rowIndex++);
				for (int col = 0; col < dataRow.size(); col++) {
					row.createCell(col).setCellValue(nullToEmpty(dataRow.get(col)));
				}
			}

			for (int i = 0; i < headers.size(); i++) {
				sheet.setColumnWidth(i, 22 * 256);
			}
			workbook.write(out);
			return out.toByteArray();
		} catch (IOException ex) {
			throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Không thể tạo tệp bảng điểm XLSX");
		}
	}

	private String escapeCsvCell(String raw) {
		String value = raw == null ? "" : raw;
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

	private record GroupMilestoneKey(Long groupId, Long milestoneId) {
	}
}
