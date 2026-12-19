package com.ooad.portal.application.controller;

import com.ooad.portal.common.dto.ApiResponse;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Health check endpoint verifying service availability.
 *
 * @author @Sonsiunhan
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

	@GetMapping("/health")
	public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
		Map<String, Object> payload = Map.of("status", "UP", "service", "enterprise-student-portal-backend",
				"timestamp", Instant.now().toString());
		return ResponseEntity.ok(ApiResponse.ok(payload));
	}
}
