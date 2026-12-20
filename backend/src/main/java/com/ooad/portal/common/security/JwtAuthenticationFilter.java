package com.ooad.portal.common.security;

import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Validates incoming Bearer JWTs, enforces logout revocation, account lock
 * status, and 60-minute inactivity timeout, and loads current RBAC authorities
 * on every authenticated request (UC01, P1-04).
 *
 * @author @Sonsiunhan
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final String BEARER_PREFIX = "Bearer ";

	private final JwtTokenService jwtTokenService;
	private final TokenRevocationStore revocationStore;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;

	public JwtAuthenticationFilter(JwtTokenService jwtTokenService, TokenRevocationStore revocationStore,
			UserRepository userRepository, RoleRepository roleRepository) {
		this.jwtTokenService = jwtTokenService;
		this.revocationStore = revocationStore;
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
			filterChain.doFilter(request, response);
			return;
		}

		String rawToken = authHeader.substring(BEARER_PREFIX.length()).trim();
		Instant now = Instant.now();
		Optional<JwtTokenService.ParsedToken> parsedOpt = jwtTokenService.parseToken(rawToken);
		if (parsedOpt.isEmpty() || revocationStore.isRevoked(parsedOpt.get().jti(), now)) {
			filterChain.doFilter(request, response);
			return;
		}

		JwtTokenService.ParsedToken parsed = parsedOpt.get();
		Optional<User> userOpt = userRepository.findById(parsed.userId());
		if (userOpt.isEmpty()) {
			filterChain.doFilter(request, response);
			return;
		}

		User user = userOpt.get();
		if (user.getStatus() != AccountStatus.ACTIVE || user.isLocked(now) || isSessionInactive(user, now)) {
			filterChain.doFilter(request, response);
			return;
		}

		user.touchActivity(now);
		userRepository.save(user);

		Role role = roleRepository.findWithPermissionsById(user.getRole().getId()).orElse(user.getRole());
		List<GrantedAuthority> authorities = buildAuthorities(role);
		PortalUserPrincipal principal = new PortalUserPrincipal(user.getId(), user.getEmail(), role.getCode(),
				authorities);

		UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(principal, null,
				authorities);
		authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
		SecurityContextHolder.getContext().setAuthentication(authentication);

		filterChain.doFilter(request, response);
	}

	private boolean isSessionInactive(User user, Instant now) {
		Instant lastActivity = user.getLastActivityAt();
		if (lastActivity == null) {
			return false;
		}
		Duration timeout = Duration.ofMinutes(jwtTokenService.getInactivityTimeoutMinutes());
		return lastActivity.plus(timeout).isBefore(now);
	}

	private List<GrantedAuthority> buildAuthorities(Role role) {
		List<GrantedAuthority> authorities = new ArrayList<>();
		authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getCode()));
		for (Permission permission : role.getPermissions()) {
			authorities.add(new SimpleGrantedAuthority(permission.getCode()));
		}
		return authorities;
	}
}
