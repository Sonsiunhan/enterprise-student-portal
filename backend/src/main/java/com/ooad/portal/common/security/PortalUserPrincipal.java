package com.ooad.portal.common.security;

import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Immutable authenticated principal stored in Spring SecurityContext.
 *
 * @author @Sonsiunhan
 */
public record PortalUserPrincipal(Long userId, String email, String roleCode,
		List<GrantedAuthority> grantedAuthorities) implements UserDetails {

	public PortalUserPrincipal {
		grantedAuthorities = grantedAuthorities == null ? List.of() : List.copyOf(grantedAuthorities);
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return grantedAuthorities;
	}

	@Override
	public String getPassword() {
		return null;
	}

	@Override
	public String getUsername() {
		return email;
	}
}
