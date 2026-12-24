package com.ooad.portal.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ooad.portal.common.dto.ApiResponse;
import com.ooad.portal.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless Spring Security configuration enabling JWT authentication, RBAC
 * method security, CORS, and JSON {@link ApiResponse} error responses.
 *
 * @author @Sonsiunhan
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

	private final JwtAuthenticationFilter jwtAuthenticationFilter;
	private final AuditHttpRequestFilter auditHttpRequestFilter;
	private final ObjectMapper objectMapper;
	private final List<String> allowedOrigins;

	public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
			AuditHttpRequestFilter auditHttpRequestFilter, ObjectMapper objectMapper,
			@Value("${app.cors.allowed-origins:http://localhost:3000}") String allowedOriginsCsv) {
		this.jwtAuthenticationFilter = jwtAuthenticationFilter;
		this.auditHttpRequestFilter = auditHttpRequestFilter;
		this.objectMapper = objectMapper;
		this.allowedOrigins = Arrays.stream(allowedOriginsCsv.split(",")).map(String::trim).filter(s -> !s.isEmpty())
				.toList();
	}

	/**
	 * Configures the stateless REST API security filter chain and public endpoints.
	 *
	 * @author @Sonsiunhan
	 */
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http.csrf(AbstractHttpConfigurer::disable).cors(cors -> cors.configurationSource(corsConfigurationSource()))
				.sessionManagement(session -> session
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/v1/health", "/actuator/health", "/actuator/info", "/api/v1/auth/login",
								"/api/v1/enterprises/register", "/ws/**")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/files/presign-upload",
								"/api/v1/files/confirm-upload")
						.permitAll().anyRequest().authenticated())
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((req, res, authEx) -> writeErrorResponse(res, ErrorCode.UNAUTHORIZED))
						.accessDeniedHandler((req, res, deniedEx) -> writeErrorResponse(res, ErrorCode.FORBIDDEN)))
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterAfter(auditHttpRequestFilter, JwtAuthenticationFilter.class);

		return http.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(allowedOrigins);
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Idempotency-Key"));
		config.setAllowCredentials(true);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}

	private void writeErrorResponse(HttpServletResponse response, ErrorCode errorCode) throws IOException {
		response.setStatus(errorCode.getHttpStatus().value());
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		ApiResponse<Void> body = ApiResponse.error(errorCode.getCode(), errorCode.getDefaultMessage());
		objectMapper.writeValue(response.getWriter(), body);
	}
}
