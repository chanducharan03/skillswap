package com.skillswap.dto.response;

/**
 * Returned after successful registration or login.
 */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserProfileResponse user
) {
    public static AuthResponse bearer(String token, long expiresInMs, UserProfileResponse user) {
        return new AuthResponse(token, "Bearer", expiresInMs, user);
    }
}
