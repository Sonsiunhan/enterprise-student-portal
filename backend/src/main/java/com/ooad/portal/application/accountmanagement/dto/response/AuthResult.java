package com.ooad.portal.application.accountmanagement.dto.response;

/**
 * Immutable authentication response containing a Bearer JWT and user profile
 * summary (UC01, [7] IAuthentication).
 *
 * @author @Sonsiunhan
 */
public record AuthResult(String accessToken, String tokenType, long expiresInSeconds, AuthenticatedUserResponse user) {
}
