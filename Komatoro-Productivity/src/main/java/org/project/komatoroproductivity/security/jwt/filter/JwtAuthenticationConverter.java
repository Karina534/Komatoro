package org.project.komatoroproductivity.security.jwt.filter;

import jakarta.servlet.http.HttpServletRequest;
import org.project.komatoroproductivity.security.jwt.JwtToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationConverter;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.util.StringUtils;

import java.util.function.Function;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;

public class JwtAuthenticationConverter implements AuthenticationConverter{
    private final Function<String, JwtToken> accessTokenStringDeserializer;

    public JwtAuthenticationConverter(Function<String, JwtToken> accessTokenStringDeserializer) {
        this.accessTokenStringDeserializer = accessTokenStringDeserializer;
    }

    @Override
    public Authentication convert(HttpServletRequest request) {
        var header = request.getHeader(AUTHORIZATION);

        if (header == null){
            return null;

        } else {
            header = header.trim();
            if (!StringUtils.startsWithIgnoreCase(header, "Bearer")){
                return null;

            } else if (header.equalsIgnoreCase("Bearer")) {
                throw new BadCredentialsException("Empty bearer authentication token");

            } else {
                var token = header.substring(7);

                var accessToken = this.accessTokenStringDeserializer.apply(token);
                if (accessToken != null){
                    return new PreAuthenticatedAuthenticationToken(accessToken, token);
                }
            }
        }
        return null;
    }
}


