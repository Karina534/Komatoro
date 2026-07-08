package org.project.komatoroproductivity.config;

import org.project.komatoroproductivity.security.jwt.JwtToken;
import org.project.komatoroproductivity.security.jwt.service.JwtAuthenticationUserDetailsService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.authentication.AuthenticationFilter;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationProvider;
import org.springframework.security.web.csrf.CsrfFilter;

import java.util.function.Function;

public class JwtAuthenticationConfigurer
        extends AbstractHttpConfigurer<JwtAuthenticationConfigurer, HttpSecurity> {
    private Function<String, JwtToken> accessTokenStringDeserializer;

    @Override
    public void configure(HttpSecurity builder) throws Exception {
        var jwtAuthenticationFilter = new AuthenticationFilter(
                builder.getSharedObject(AuthenticationManager.class),
                new org.project.komatoroproductivity.security.jwt.filter.JwtAuthenticationConverter(
                        this.accessTokenStringDeserializer
                )
        );
        jwtAuthenticationFilter.setSuccessHandler((request, response, authentication) -> {
            CsrfFilter.skipRequest(request);
        });
        jwtAuthenticationFilter.setFailureHandler((request, response, exception) -> {
            response.sendError(401);
        });

        var provider = new PreAuthenticatedAuthenticationProvider();
        provider.setPreAuthenticatedUserDetailsService(new JwtAuthenticationUserDetailsService());

        builder.authenticationProvider(provider);
        builder.addFilterBefore(jwtAuthenticationFilter, CsrfFilter.class);
    }

    public JwtAuthenticationConfigurer accessTokenStringDeserializer(Function<String, JwtToken> accessTokenStringDeserializer) {
        this.accessTokenStringDeserializer = accessTokenStringDeserializer;
        return this;
    }
}


