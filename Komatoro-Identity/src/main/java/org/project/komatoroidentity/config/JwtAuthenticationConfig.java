package org.project.komatoroidentity.config;

import jakarta.servlet.http.HttpServletResponse;
import org.project.komatoroidentity.security.jwt.JwtToken;
import org.project.komatoroidentity.security.jwt.filter.JwtAuthenticationConverter;
import org.project.komatoroidentity.security.jwt.filter.JwtLogoutFilter;
import org.project.komatoroidentity.security.jwt.filter.RefreshJwtTokenFilter;
import org.project.komatoroidentity.security.jwt.filter.RequestJwtTokenFilter;
import org.project.komatoroidentity.security.jwt.service.JwtAuthenticationUserDetailsService;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.ExceptionTranslationFilter;
import org.springframework.security.web.authentication.AuthenticationFilter;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationProvider;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.Objects;
import java.util.function.Function;

/**
 * Конфигуратор, который добавляет в цепочку фильтров фильтры отвечающие за работу с jwt токенами
 */
public class JwtAuthenticationConfig
        extends AbstractHttpConfigurer<JwtAuthenticationConfig, HttpSecurity> {

    private RequestMatcher requestMatcher = PathPatternRequestMatcher
            .withDefaults().matcher(HttpMethod.POST, "/api/users/login/token");

    private Function<Authentication, JwtToken> refreshTokenFactory;

    private Function<JwtToken, JwtToken> accessTokenFactory;

    private Function<JwtToken, String> accessTokenSerializer = Objects::toString;

    private Function<JwtToken, String> refreshTokenSerializer = Objects::toString;
    private Function<String, JwtToken> accessTokenStringDeserializer;
    private Function<String, JwtToken> refreshTokenStringDeserializer;
    private JdbcTemplate jdbcTemplate;

    @Override
    public void init(HttpSecurity builder) throws Exception {
        var csrfConfigurer = builder.getConfigurer(CsrfConfigurer.class);
        if (csrfConfigurer != null){
            csrfConfigurer.ignoringRequestMatchers(this.requestMatcher);
        }
    }

    @Override
    public void configure(HttpSecurity builder) throws Exception {
        var requestJwtTokenFilter = new RequestJwtTokenFilter(this.refreshTokenFactory, this.accessTokenFactory);
        requestJwtTokenFilter.setRequestMatcher(this.requestMatcher);
        requestJwtTokenFilter.setRefreshTokenSerializer(this.refreshTokenSerializer);
        requestJwtTokenFilter.setAccessTokenSerializer(this.accessTokenSerializer);

        var jwtAuthenticationFilter = new AuthenticationFilter(
                builder.getSharedObject(AuthenticationManager.class),
                new JwtAuthenticationConverter(
                    this.accessTokenStringDeserializer,
                    this.refreshTokenStringDeserializer
                )
        );
        jwtAuthenticationFilter.setSuccessHandler((request, response, authentication) -> {
            CsrfFilter.skipRequest(request);
        });
        jwtAuthenticationFilter.setFailureHandler((request, response, exception) -> {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        });

        var refreshJwtTokenFilter = new RefreshJwtTokenFilter(this.refreshTokenStringDeserializer, this.accessTokenFactory);
        refreshJwtTokenFilter.setAccessTokenSerializer(this.accessTokenSerializer);

        var jwtLogoutFilter = new JwtLogoutFilter(this.refreshTokenStringDeserializer, this.jdbcTemplate);

        var provider = new PreAuthenticatedAuthenticationProvider();
        provider.setPreAuthenticatedUserDetailsService(new JwtAuthenticationUserDetailsService(this.jdbcTemplate));

        builder.addFilterBefore(requestJwtTokenFilter, ExceptionTranslationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, CsrfFilter.class)
                .addFilterBefore(refreshJwtTokenFilter, ExceptionTranslationFilter.class)
                .addFilterBefore(jwtLogoutFilter, ExceptionTranslationFilter.class)
                .authenticationProvider(provider);
    }

    public JwtAuthenticationConfig requestMatcher(RequestMatcher requestMatcher) {
        this.requestMatcher = requestMatcher;
        return this;
    }

    public JwtAuthenticationConfig refreshTokenFactory(Function<Authentication, JwtToken> refreshTokenFactory) {
        this.refreshTokenFactory = refreshTokenFactory;
        return this;
    }

    public JwtAuthenticationConfig accessTokenFactory(Function<JwtToken, JwtToken> accessTokenFactory) {
        this.accessTokenFactory = accessTokenFactory;
        return this;
    }

    public JwtAuthenticationConfig accessTokenSerializer(Function<JwtToken, String> accessTokenSerializer) {
        this.accessTokenSerializer = accessTokenSerializer;
        return this;
    }

    public JwtAuthenticationConfig refreshTokenSerializer(Function<JwtToken, String> refreshTokenSerializer) {
        this.refreshTokenSerializer = refreshTokenSerializer;
        return this;
    }

    public JwtAuthenticationConfig accessTokenStringDeserializer(Function<String, JwtToken> accessTokenStringDeserializer) {
        this.accessTokenStringDeserializer = accessTokenStringDeserializer;
        return this;
    }

    public JwtAuthenticationConfig refreshTokenStringDeserializer(Function<String, JwtToken> refreshTokenStringDeserializer) {
        this.refreshTokenStringDeserializer = refreshTokenStringDeserializer;
        return this;
    }

    public JwtAuthenticationConfig jdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        return this;
    }
}
