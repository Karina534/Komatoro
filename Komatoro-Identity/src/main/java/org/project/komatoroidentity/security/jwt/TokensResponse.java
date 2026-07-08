package org.project.komatoroidentity.security.jwt;

public record TokensResponse(
        String accessToken, String accessTokenExpiry,
        String refreshToken, String refreshTokenExpiry
) {
}
