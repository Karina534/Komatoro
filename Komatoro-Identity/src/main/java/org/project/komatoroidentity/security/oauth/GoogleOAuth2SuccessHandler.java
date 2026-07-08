package org.project.komatoroidentity.security.oauth;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.project.komatoroidentity.model.User;
import org.project.komatoroidentity.security.jwt.JwtToken;
import org.project.komatoroidentity.security.jwt.TokensResponse;
import org.project.komatoroidentity.security.jwt.factory.DefaultAccessTokenFactory;
import org.project.komatoroidentity.security.jwt.factory.DefaultRefreshTokenFactory;
import org.project.komatoroidentity.security.jwt.serializer.AccessTokenSerializer;
import org.project.komatoroidentity.security.jwt.serializer.RefreshTokenSerializer;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RequiredArgsConstructor
@Component
public class GoogleOAuth2SuccessHandler implements AuthenticationSuccessHandler {
    private final ObjectMapper objectMapper;
    private final GoogleOAuth2UserService auth2UserService;
    private final DefaultAccessTokenFactory accessTokenFactory;
    private final DefaultRefreshTokenFactory refreshTokenFactory;
    private final AccessTokenSerializer accessTokenSerializer;
    private final RefreshTokenSerializer refreshTokenSerializer;
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        OidcUser oidcUser = (OidcUser) authentication.getPrincipal();
        User user = auth2UserService.findOrCreate(oidcUser);

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user.getId(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
        );

        JwtToken refreshToken = refreshTokenFactory.apply(auth);
        JwtToken accessToken = accessTokenFactory.apply(refreshToken);

        Cookie cookie = new Cookie("refresh-token", refreshTokenSerializer.apply(refreshToken));
        cookie.setHttpOnly(true);
        cookie.setPath("/auth");
        cookie.setSecure(false);
        cookie.setMaxAge((int) ChronoUnit.SECONDS.between(Instant.now(), refreshToken.expiresAt()));

        TokensResponse tokensResponse = new TokensResponse(
                accessTokenSerializer.apply(accessToken),
                accessToken.expiresAt().toString(),
                null,
                null
        );

        response.addCookie(cookie);
        response.setStatus(HttpServletResponse.SC_OK);
        objectMapper.writeValue(response.getWriter(), tokensResponse);
    }
}
