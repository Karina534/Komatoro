package org.example.komatoro.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.crypto.DirectDecrypter;
import com.nimbusds.jose.crypto.DirectEncrypter;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.example.komatoro.security.jwt.serializer.AccessTokenSerializer;
import org.example.komatoro.security.jwt.serializer.JwtAccessTokenJwsStringDeserializer;
import org.example.komatoro.security.jwt.serializer.JwtRefreshTokenJweStringDeserializer;
import org.example.komatoro.security.jwt.serializer.RefreshTokenSerializer;
import org.example.komatoro.security.jwt.factory.DefaultAccessTokenFactory;
import org.example.komatoro.security.jwt.factory.DefaultRefreshTokenFactory;
import org.example.komatoro.security.oauth.GoogleOAuth2SuccessHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.text.ParseException;

@Slf4j
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final RequestMatcher LOGIN = PathPatternRequestMatcher
            .withDefaults().matcher(HttpMethod.POST, "/api/users/login/token");

    private static final RequestMatcher REFRESH_AND_LOGOUT = new OrRequestMatcher(
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/auth/refresh/token"),
            PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/auth/logout")
    );

    private final BasicAuthenticationEntryPoint basicAuthenticationEntryPoint = new BasicAuthenticationEntryPoint();

    @Bean
    public AccessTokenSerializer accessTokenSerializer(@Value("${jwt.access-token-key}") String accessTokenKey)
            throws ParseException, JOSEException {
        return new AccessTokenSerializer(
                new MACSigner(OctetSequenceKey.parse(accessTokenKey))
        );
    }

    @Bean
    public RefreshTokenSerializer refreshTokenSerializer(@Value("${jwt.refresh-token-key}") String refreshTokenKey)
            throws ParseException, JOSEException {
        return new RefreshTokenSerializer(
                new DirectEncrypter(OctetSequenceKey.parse(refreshTokenKey))
        );
    }

    @Bean
    public JwtAuthenticationConfigurer jwtConfigurer(
            @Value("${jwt.access-token-key}") String accessTokenKey,
            @Value("${jwt.refresh-token-key}") String refreshTokenKey,
            JdbcTemplate jdbcTemplate,
            DefaultAccessTokenFactory accessTokenFactory,
            DefaultRefreshTokenFactory refreshTokenFactory,
            AccessTokenSerializer accessTokenSerializer,
            RefreshTokenSerializer refreshTokenSerializer
    ) throws ParseException, JOSEException {
        return new JwtAuthenticationConfigurer()
                .accessTokenFactory(accessTokenFactory)
                .refreshTokenFactory(refreshTokenFactory)
                .accessTokenSerializer(accessTokenSerializer)
                .refreshTokenSerializer(refreshTokenSerializer)
                .accessTokenStringDeserializer(new JwtAccessTokenJwsStringDeserializer(
                        new MACVerifier(OctetSequenceKey.parse(accessTokenKey))
                ))
                .refreshTokenStringDeserializer(new JwtRefreshTokenJweStringDeserializer(
                        new DirectDecrypter(OctetSequenceKey.parse(refreshTokenKey))
                ))
                .jdbcTemplate(jdbcTemplate);
    }

    @Bean
    @Order(0)
    public SecurityFilterChain oauthChain(HttpSecurity http, GoogleOAuth2SuccessHandler successHandler) throws Exception{
        return http
                .securityMatcher("/oauth2/**", "/login/oauth2/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(oauth -> oauth.anyRequest().permitAll())
                .oauth2Login(oauth -> oauth.successHandler(successHandler))
                .build();
    }

    @Bean
    @Order(1)
    public SecurityFilterChain loginChain(HttpSecurity http, JwtAuthenticationConfigurer jwtAuthenticationConfigurer) throws Exception {
        return http.securityMatcher(LOGIN)
                .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        .sessionAuthenticationStrategy((authentication, request, response) -> {}))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults())
                .authorizeHttpRequests(authorize ->
                        authorize.requestMatchers(LOGIN).permitAll()
                        .requestMatchers("/api/v1/users/registration", "/error").permitAll()
                        .requestMatchers("/swagger-ui/**").permitAll()
                        .anyRequest().hasAnyAuthority("ROLE_USER", "ROLE_ADMIN"))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(basicAuthenticationEntryPoint))
                .with(jwtAuthenticationConfigurer, Customizer.withDefaults())
                .build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain refreshAndLogoutFilterChain(HttpSecurity http, JwtAuthenticationConfigurer jwtAuthenticationConfigurer) throws Exception {
        return http.securityMatcher(REFRESH_AND_LOGOUT)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        .sessionAuthenticationStrategy((authentication, request, response) -> {}))
                .httpBasic(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/auth/refresh/token").hasAuthority("ROLE_REFRESH")
                        .requestMatchers("/auth/logout").hasAuthority("ROLE_LOGOUT"))
                .with(jwtAuthenticationConfigurer, Customizer.withDefaults())
                .build();
    }

    @Bean
    @Order(3)
    public SecurityFilterChain defaultFilterChain(
            HttpSecurity http, JwtAuthenticationConfigurer jwtAuthenticationConfigurer) throws Exception{
            return http.securityMatcher("/**")
                    .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .csrf(AbstractHttpConfigurer::disable)
                    .httpBasic(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authorize -> authorize
                            .requestMatchers("/api/v1/users/registration", "/api/v1/users/email/confirm", "/error").permitAll()
                            .requestMatchers("/swagger-ui/**").permitAll()
                            .anyRequest().hasAnyAuthority("ROLE_USER", "ROLE_ADMIN"))
                    .with(jwtAuthenticationConfigurer, Customizer.withDefaults())
                    .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }
}
