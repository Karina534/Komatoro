package org.example.komatoro.config;

import com.nimbusds.jose.KeyLengthException;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import org.example.komatoro.mail.EmailVerificationTokenSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.text.ParseException;

@Configuration
public class MailConfig {
    @Bean
    public EmailVerificationTokenSerializer emailVerificationTokenSerializer(
            @Value("${jwt.email-token-key}") String emailTokenKey
    ) throws ParseException, KeyLengthException {
        return new EmailVerificationTokenSerializer(new MACSigner(OctetSequenceKey.parse(emailTokenKey)));
    }
}
