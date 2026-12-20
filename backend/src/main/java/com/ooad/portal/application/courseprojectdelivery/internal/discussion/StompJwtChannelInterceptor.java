package com.ooad.portal.application.courseprojectdelivery.internal.discussion;

import com.ooad.portal.common.security.JwtTokenService;
import com.ooad.portal.common.security.PortalUserPrincipal;
import com.ooad.portal.common.security.TokenRevocationStore;
import com.ooad.portal.domain.accountmanagement.AccountStatus;
import com.ooad.portal.domain.accountmanagement.Permission;
import com.ooad.portal.domain.accountmanagement.Role;
import com.ooad.portal.domain.accountmanagement.User;
import com.ooad.portal.persistence.repository.accountmanagement.RoleRepository;
import com.ooad.portal.persistence.repository.accountmanagement.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP WebSocket {@code CONNECT} frames using the standard
 * Bearer JWT token and binds {@link PortalUserPrincipal} to the WebSocket
 * session (UC15).
 *
 * @author @Sonsiunhan
 */
@Component
public class StompJwtChannelInterceptor implements ChannelInterceptor {

	private static final String BEARER_PREFIX = "Bearer ";

	private final JwtTokenService jwtTokenService;
	private final TokenRevocationStore revocationStore;
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;

	public StompJwtChannelInterceptor(JwtTokenService jwtTokenService, TokenRevocationStore revocationStore,
			UserRepository userRepository, RoleRepository roleRepository) {
		this.jwtTokenService = jwtTokenService;
		this.revocationStore = revocationStore;
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (accessor == null || accessor.getCommand() != StompCommand.CONNECT) {
			return message;
		}

		String authHeader = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
		if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
			throw new AccessDeniedException("Missing Bearer JWT on STOMP CONNECT");
		}

		String rawToken = authHeader.substring(BEARER_PREFIX.length()).trim();
		Instant now = Instant.now();
		Optional<JwtTokenService.ParsedToken> parsedOpt = jwtTokenService.parseToken(rawToken);
		if (parsedOpt.isEmpty() || revocationStore.isRevoked(parsedOpt.get().jti(), now)) {
			throw new AccessDeniedException("Invalid or revoked JWT on STOMP CONNECT");
		}

		User user = userRepository.findById(parsedOpt.get().userId())
				.orElseThrow(() -> new AccessDeniedException("User not found for STOMP session"));
		if (user.getStatus() != AccountStatus.ACTIVE || user.isLocked(now)) {
			throw new AccessDeniedException("Inactive or locked account on STOMP CONNECT");
		}

		Role role = roleRepository.findWithPermissionsById(user.getRole().getId()).orElse(user.getRole());
		List<GrantedAuthority> authorities = new ArrayList<>();
		authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getCode()));
		for (Permission perm : role.getPermissions()) {
			authorities.add(new SimpleGrantedAuthority(perm.getCode()));
		}

		PortalUserPrincipal principal = new PortalUserPrincipal(user.getId(), user.getEmail(), role.getCode(),
				authorities);
		accessor.setUser(new UsernamePasswordAuthenticationToken(principal, null, authorities));
		return message;
	}
}
