package com.ooad.portal.services.notification.internal.email;

import com.ooad.portal.services.notification.NotificationEvent;
import com.ooad.portal.services.notification.NotificationEventType;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Renders structured, responsive Vietnamese business HTML emails tailored to
 * each {@link NotificationEventType} with branded header, metadata summary, and
 * direct portal action link.
 *
 * @author @Sonsiunhan
 */
final class EmailTemplateRenderer {

	private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM/yyyy")
			.withZone(VIETNAM_ZONE);
	private static final String DEFAULT_PORTAL_URL = "http://localhost:3000";

	private EmailTemplateRenderer() {
	}

	static String renderHtml(String subject, String body, NotificationEvent event, String senderName) {
		NotificationEventType type = event != null ? event.eventType() : null;
		EventTemplateMeta meta = resolveMeta(type, event != null ? event.referenceId() : null);

		String safeSender = escapeHtml(
				senderName != null && !senderName.isBlank() ? senderName : "Enterprise – Student Portal");
		String safeSubject = escapeHtml(subject != null ? subject : "Thông báo hệ thống");
		String safeBody = escapeHtml(body != null ? body : "").replace("\n", "<br/>");
		String safeCategory = escapeHtml(meta.category());
		String safeGreeting = escapeHtml(meta.greeting());
		String safeCtaLabel = escapeHtml(meta.ctaLabel());
		String portalBase = resolvePortalBaseUrl();
		String safeCtaUrl = escapeHtml(portalBase + meta.targetPath());

		Instant occurredAt = event != null && event.occurredAt() != null ? event.occurredAt() : Instant.now();
		String formattedTime = escapeHtml(TIME_FMT.format(occurredAt));
		String referenceRow = buildReferenceRow(event);

		return """
				<!DOCTYPE html>
				<html lang="vi">
				<head>
				  <meta charset="UTF-8"/>
				  <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
				  <title>%s</title>
				</head>
				<body style="margin:0;padding:24px 12px;background-color:#E6F0FA;font-family:'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#0E3558;">
				  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:620px;margin:0 auto;background-color:#FFFFFF;border-radius:16px;overflow:hidden;border:1px solid #CFE0F0;box-shadow:0 10px 30px rgba(19,73,121,0.08);">
				    <tr>
				      <td style="background:linear-gradient(135deg,#0E3558 0%%,#134979 60%%,#1D5D96 100%%);padding:24px 28px;color:#FFFFFF;">
				        <div style="font-size:12px;font-weight:700;letter-spacing:0.08em;text-transform:uppercase;color:#2FD3A0;margin-bottom:6px;">
				          %s
				        </div>
				        <div style="font-size:20px;font-weight:700;line-height:1.35;">
				          %s
				        </div>
				        <div style="font-size:13px;color:#DCEBFB;margin-top:6px;">
				          %s
				        </div>
				      </td>
				    </tr>
				    <tr>
				      <td style="padding:28px;">
				        <p style="margin:0 0 14px 0;font-size:15px;font-weight:600;color:#0E3558;">
				          %s
				        </p>
				        <div style="margin:0 0 22px 0;font-size:14.5px;line-height:1.7;color:#1F3A52;">
				          %s
				        </div>
				        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background-color:#EFF6FC;border:1px solid #D2E3F3;border-radius:12px;margin-bottom:24px;">
				          <tr>
				            <td style="padding:14px 18px;font-size:13px;line-height:1.7;color:#335473;">
				              <div><strong style="color:#0E3558;">Loại nghiệp vụ:</strong> %s</div>
				              %s
				              <div><strong style="color:#0E3558;">Thời điểm ghi nhận:</strong> %s (GMT+7)</div>
				            </td>
				          </tr>
				        </table>
				        <table role="presentation" cellspacing="0" cellpadding="0">
				          <tr>
				            <td style="border-radius:999px;background-color:#134979;">
				              <a href="%s" style="display:inline-block;padding:12px 24px;font-size:14px;font-weight:600;color:#FFFFFF;text-decoration:none;border-radius:999px;">
				                %s &rarr;
				              </a>
				            </td>
				          </tr>
				        </table>
				        <p style="margin:22px 0 0 0;font-size:12.5px;line-height:1.6;color:#527391;">
				          Nếu nút bấm trên không mở được, vui lòng truy cập trực tiếp đường dẫn:<br/>
				          <a href="%s" style="color:#134979;word-break:break-all;">%s</a>
				        </p>
				      </td>
				    </tr>
				    <tr>
				      <td style="background-color:#F7FAFD;border-top:1px solid #DCEBFB;padding:18px 28px;font-size:12px;line-height:1.6;color:#527391;">
				        <div><strong>%s</strong> — Hệ thống kết nối dự án Doanh nghiệp &amp; Sinh viên</div>
				        <div>Đây là email nghiệp vụ được gửi tự động từ hệ thống, vui lòng không phản hồi trực tiếp thư này.</div>
				      </td>
				    </tr>
				  </table>
				</body>
				</html>
				"""
				.formatted(safeSubject, safeCategory, safeSubject, safeSender, safeGreeting, safeBody, safeCategory,
						referenceRow, formattedTime, safeCtaUrl, safeCtaLabel, safeCtaUrl, safeCtaUrl, safeSender);
	}

	private static String buildReferenceRow(NotificationEvent event) {
		if (event == null || event.referenceId() == null) {
			return "";
		}
		String refLabel = event.referenceType() != null && !event.referenceType().isBlank()
				? event.referenceType() + " #" + event.referenceId()
				: "#" + event.referenceId();
		return "<div><strong style=\"color:#0E3558;\">Mã tham chiếu:</strong> " + escapeHtml(refLabel) + "</div>";
	}

	private static String escapeHtml(String input) {
		if (input == null) {
			return "";
		}
		return input.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
				.replace("'", "&#39;");
	}

	private static String resolvePortalBaseUrl() {
		String configured = System.getenv("FRONTEND_BASE_URL");
		if (configured != null && !configured.isBlank()) {
			return configured.endsWith("/") ? configured.substring(0, configured.length() - 1) : configured;
		}
		return DEFAULT_PORTAL_URL;
	}

	private static EventTemplateMeta resolveMeta(NotificationEventType type, Long referenceId) {
		if (type == null) {
			return new EventTemplateMeta("Thông báo hệ thống", "Kính gửi Quý người dùng,", "Mở cổng thông tin",
					"/login");
		}
		String idParam = referenceId != null ? "?highlight=" + referenceId : "";
		return switch (type) {
			case ENTERPRISE_REGISTERED -> new EventTemplateMeta("Xác minh Doanh nghiệp",
					"Kính gửi Ban Quản trị hệ thống,", "Xem hồ sơ doanh nghiệp",
					"/admin/enterprises" + (referenceId != null ? "?open=" + referenceId : ""));
			case ENTERPRISE_VERIFICATION_DECIDED -> new EventTemplateMeta("Kết quả Xác minh Tài khoản",
					"Kính gửi Quý Doanh nghiệp,", "Đăng nhập quản lý yêu cầu", "/enterprise/requirements");
			case REQUIREMENT_SUBMITTED,
					REQUIREMENT_REVIEWED ->
				new EventTemplateMeta("Yêu cầu Dự án Doanh nghiệp", "Kính gửi Quý Thầy/Cô và Doanh nghiệp,",
						"Xem chi tiết yêu cầu",
						"/lecturer/requirements" + (referenceId != null ? "?open=" + referenceId : ""));
			case TASK_ASSIGNED -> new EventTemplateMeta("Giao Bài tập Dự án Mới", "Chào bạn Sinh viên,",
					"Xem bài tập lớp học phần", "/student/assignments" + idParam);
			case GROUP_INVITATION_SENT -> new EventTemplateMeta("Lời mời Tham gia Nhóm Dự án", "Chào bạn Sinh viên,",
					"Phản hồi lời mời nhóm", "/student/groups" + idParam);
			case GROUP_INVITATION_RESPONDED -> new EventTemplateMeta("Cập nhật Thành viên Nhóm", "Chào Trưởng nhóm,",
					"Xem danh sách nhóm", "/student/groups" + idParam);
			case SUBMISSION_UPLOADED ->
				new EventTemplateMeta("Bàn giao Sản phẩm Theo Mốc", "Kính gửi Quý Thầy/Cô và thành viên nhóm,",
						"Xem bài nộp trên hệ thống", "/lecturer/grading" + idParam);
			case DEADLINE_EXTENDED -> new EventTemplateMeta("Điều chỉnh Thời hạn Nộp bài", "Chào bạn Sinh viên,",
					"Xem mốc nộp bài mới", "/student/submissions" + idParam);
			case ACCEPTANCE_RECORDED -> new EventTemplateMeta("Kết quả Nghiệm thu Doanh nghiệp", "Chào bạn Sinh viên,",
					"Xem nhận xét nghiệm thu", "/student/results" + idParam);
			case GRADE_PUBLISHED -> new EventTemplateMeta("Công bố Điểm Học thuật", "Chào bạn Sinh viên,",
					"Xem bảng điểm chi tiết", "/student/results" + idParam);
			default ->
				new EventTemplateMeta("Thông báo Hệ thống", "Kính gửi Quý người dùng,", "Truy cập hệ thống", "/login");
		};
	}

	private record EventTemplateMeta(String category, String greeting, String ctaLabel, String targetPath) {
	}
}
