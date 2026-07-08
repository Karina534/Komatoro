package org.project.komatoroidentity.security.jwt.factory;

import lombok.Getter;
import lombok.Setter;
import org.project.komatoroidentity.security.jwt.JwtToken;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;

@Component
@Getter
@Setter
public class DefaultAccessTokenFactory implements Function<JwtToken, JwtToken> {
    private Duration tokenDuration = Duration.ofMinutes(15);

    @Override
    public JwtToken apply(JwtToken jwtToken) {
        List<String> authorities = jwtToken.authorities().stream()
                .filter(a -> !a.equals("ROLE_REFRESH") && !a.equals("ROLE_LOGOUT"))
                .map(auth -> auth.substring(7))
                .toList();

        return new JwtToken(
                jwtToken.id(),
                jwtToken.subject(),
                authorities,
                jwtToken.createdAt(),
                Instant.now().plus(tokenDuration)
        );
    }
}
