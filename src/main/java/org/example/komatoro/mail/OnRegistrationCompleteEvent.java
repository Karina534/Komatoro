package org.example.komatoro.mail;

import lombok.Getter;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.model.User;
import org.springframework.context.ApplicationEvent;

import java.util.Locale;

@Getter
public class OnRegistrationCompleteEvent extends ApplicationEvent {
    private final String email;
    private final String token;
    private final String appUrl;
    private final Locale locale;

    public OnRegistrationCompleteEvent(String email, String token, String appUrl, Locale locale) {
        super(email);
        this.email = email;
        this.token = token;
        this.appUrl = appUrl;
        this.locale = locale;
    }
}
