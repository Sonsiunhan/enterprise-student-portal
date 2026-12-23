package com.ooad.portal.common.security;

import com.ooad.portal.common.audit.AuditEventCommand;
import com.ooad.portal.common.audit.AuditEventPublisher;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Servlet filter that automatically emits non-blocking
 * {@link AuditEventCommand} records for security-sensitive API operations
 * (login, password change, enterprise verification, RBAC changes, task
 * assignment, submission upload, and academic grading — UC07, P1-09).
 *
 * @author @Sonsiunhan
 */
@Component
public class AuditHttpRequestFilter extends OncePerRequestFilter {

	private static final Pattern ENTERPRISE_VERIFY_PATTERN = Pattern
			.compile("^/api/v1/admin/enterprises/([^/]+)/verify$");
	private static final Pattern RBAC_PATTERN = Pattern.compile("^/api/v1/admin/(?:rbac|roles)(?:/([^/]+))?.*$");
	private static final Pattern ASSIGNMENT_PATTERN = Pattern.compile("^/api/v1/lecturer/assignments(?:/([^/]+))?.*$");
	private static final Pattern SUBMISSION_PATTERN = Pattern
			.compile("^/api/v1/milestones/([^/]+)/submissions(?:/([^/]+))?$");
	private static final Pattern GRADING_PATTERN = Pattern
			.compile("^/api/v1/(?:lecturer/assignments/([^/]+)/grades|evaluations)(?:/([^/]+))?.*$");

	private static final Pattern COMMENT_MODERATE_PATTERN = Pattern.compile("^/api/v1/comments/([^/]+)/moderate.*$");

	private final ObjectProvider<AuditEventPublisher> auditLoggerProvider;

	public AuditHttpRequestFilter(ObjectProvider<AuditEventPublisher> auditLoggerProvider) {
		this.auditLoggerProvider = auditLoggerProvider;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		AuditEventPublisher auditLogger = auditLoggerProvider.getIfAvailable();
		String uri = request.getRequestURI();
		Optional<AuditedTarget> target = auditLogger == null
				? Optional.empty()
				: matchSensitiveTarget(request.getMethod(), uri);
		boolean watchApiSecurity = auditLogger != null && uri != null && uri.startsWith("/api/");
		if (target.isEmpty() && !watchApiSecurity) {
			filterChain.doFilter(request, response);
			return;
		}

		Long actorIdBefore = resolveActorId();
		String sourceIp = resolveSourceIp(request);
		try {
			filterChain.doFilter(request, response);
		} finally {
			int status = response.getStatus();
			if (target.isPresent()) {
				Long actorId = actorIdBefore != null ? actorIdBefore : resolveActorId();
				String businessResult = resolveBusinessResult(status);
				String details = request.getMethod() + " " + uri;
				AuditedTarget matched = target.get();
				auditLogger.recordAsync(new AuditEventCommand(Instant.now(), actorId, matched.action(),
						matched.resourceType(), matched.resourceId(), sourceIp, status, businessResult, details));
			} else if (status == 401 || status == 403) {
				Long actorId = actorIdBefore != null ? actorIdBefore : resolveActorId();
				String action = status == 401 ? "UNAUTHENTICATED_ACCESS" : "ACCESS_DENIED";
				String details = request.getMethod() + " " + uri;
				auditLogger.recordAsync(new AuditEventCommand(Instant.now(), actorId, action, "SECURITY", null,
						sourceIp, status, "DENIED", details));
			}
		}
	}

	private Optional<AuditedTarget> matchSensitiveTarget(String method, String uri) {
		if (method == null || uri == null) {
			return Optional.empty();
		}
		if ("POST".equalsIgnoreCase(method) && "/api/v1/auth/login".equals(uri)) {
			return Optional.of(new AuditedTarget("AUTH_LOGIN", "AUTH", null));
		}
		if (("PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method))
				&& ("/api/v1/profile/password".equals(uri) || "/api/v1/users/me/password".equals(uri))) {
			return Optional.of(new AuditedTarget("PASSWORD_CHANGE", "USER_ACCOUNT", null));
		}
		if ("PATCH".equalsIgnoreCase(method)) {
			Matcher enterpriseMatcher = ENTERPRISE_VERIFY_PATTERN.matcher(uri);
			if (enterpriseMatcher.matches()) {
				return Optional.of(new AuditedTarget("ENTERPRISE_VERIFY", "ENTERPRISE", enterpriseMatcher.group(1)));
			}
		}
		if ("PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method) || "POST".equalsIgnoreCase(method)) {
			Matcher rbacMatcher = RBAC_PATTERN.matcher(uri);
			if (rbacMatcher.matches()) {
				return Optional.of(new AuditedTarget("RBAC_CHANGE", "RBAC", rbacMatcher.group(1)));
			}
		}
		if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method)) {
			Matcher gradingMatcher = GRADING_PATTERN.matcher(uri);
			if (gradingMatcher.matches()) {
				String resourceId = gradingMatcher.group(1) != null ? gradingMatcher.group(1) : gradingMatcher.group(2);
				return Optional.of(new AuditedTarget("ACADEMIC_GRADING", "EVALUATION", resourceId));
			}
		}
		if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method)
				|| "DELETE".equalsIgnoreCase(method)) {
			Matcher assignmentMatcher = ASSIGNMENT_PATTERN.matcher(uri);
			if (assignmentMatcher.matches()) {
				return Optional.of(new AuditedTarget("TASK_ASSIGNMENT", "ASSIGNMENT", assignmentMatcher.group(1)));
			}
		}
		if ("POST".equalsIgnoreCase(method)) {
			Matcher submissionMatcher = SUBMISSION_PATTERN.matcher(uri);
			if (submissionMatcher.matches()) {
				return Optional.of(new AuditedTarget("SUBMISSION_UPLOAD", "SUBMISSION", submissionMatcher.group(1)));
			}
		}
		if ("PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method) || "POST".equalsIgnoreCase(method)) {
			Matcher moderateMatcher = COMMENT_MODERATE_PATTERN.matcher(uri);
			if (moderateMatcher.matches()) {
				return Optional.of(new AuditedTarget("COMMENT_MODERATE", "COMMENT", moderateMatcher.group(1)));
			}
		}
		return Optional.empty();
	}

	private Long resolveActorId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof PortalUserPrincipal principal) {
			return principal.userId();
		}
		return null;
	}

	private String resolveSourceIp(HttpServletRequest request) {
		String forwardedFor = request.getHeader("X-Forwarded-For");
		if (forwardedFor != null && !forwardedFor.isBlank()) {
			return forwardedFor.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}

	private String resolveBusinessResult(int status) {
		if (status >= 200 && status < 300) {
			return "SUCCESS";
		}
		if (status == 401 || status == 403) {
			return "DENIED";
		}
		return "FAILURE";
	}

	private record AuditedTarget(String action, String resourceType, String resourceId) {
	}
}
