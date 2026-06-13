package org.example.komatoro.mail;

import lombok.Getter;
import lombok.Setter;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.security.jwt.JwtToken;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Getter
@Setter
public class DefaultEmailVerificationTokenFactory implements Function<String, JwtToken> {
    private Duration tokenDuration = Duration.ofMinutes(24*60);
    @Override
    public JwtToken apply(String email) {
        return new JwtToken(
                UUID.randomUUID(),
                email,
                List.of("ROLE_EMAIL_VERIFICATION, ROLE_USER"),
                Instant.now(),
                Instant.now().plus(tokenDuration)
        );
    }
}
