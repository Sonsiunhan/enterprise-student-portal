package com.ooad.portal.application.courseprojectdelivery;

import com.ooad.portal.application.auditandmonitoring.dto.request.ExportFormat;
import com.ooad.portal.application.auditandmonitoring.dto.response.ExportResult;
import com.ooad.portal.application.courseprojectdelivery.dto.request.ExtendMilestoneDeadlineRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SaveAcceptanceRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.request.SaveGradeRequest;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AcceptanceResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.AssignmentMilestoneResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.EnterpriseSubmissionResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.GradeResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.LecturerGroupResponse;
import com.ooad.portal.application.courseprojectdelivery.dto.response.MilestoneEvaluationResponse;
import java.util.List;

/**
 * Public evaluation interface exposed by
 * {@code Application.CourseProjectDelivery} for enterprise acceptance, lecturer
 * grading and student results (UC10, UC14, UC18).
 *
 * @author @Sonsiunhan
 */
public interface IProjectEvaluation {

	/**
	 * Extends the submission deadline on a class-specific
	 * {@code AssignmentMilestone} without affecting the enterprise template
	 * milestone or other classes (UC14, P1-06).
	 *
	 * @author @Sonsiunhan
	 */
	AssignmentMilestoneResponse extendDeadline(Long lecturerUserId, Long milestoneId,
			ExtendMilestoneDeadlineRequest request);

	/**
	 * Exports a consolidated CSV or XLSX grade report across all active student
	 * groups in the specified assignment (UC14).
	 *
	 * @author @Sonsiunhan
	 */
	ExportResult exportGrades(Long lecturerUserId, Long assignmentId, ExportFormat format);

	List<EnterpriseSubmissionResponse> getEnterpriseSubmissions(Long userId, Long milestoneId);

	AcceptanceResponse saveAcceptance(Long userId, Long submissionId, SaveAcceptanceRequest request);

	List<LecturerGroupResponse> getLecturerSubmissions(Long userId, Long milestoneId);

	GradeResponse saveGrade(Long userId, Long submissionId, SaveGradeRequest request);

	GradeResponse publishGrade(Long userId, Long evaluationId);

	List<MilestoneEvaluationResponse> getGroupEvaluations(Long userId, Long groupId);
}
