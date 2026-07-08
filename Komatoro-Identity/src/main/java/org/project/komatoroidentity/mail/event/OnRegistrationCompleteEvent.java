package org.project.komatoroidentity.mail.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Locale;

@Getter
public class OnRegistrationCompleteEvent extends ApplicationEvent {
    private final String email;
    private final String token;
    private final String appUrl;
    private final Locale locale;
    private final String subject = "Registration Confirmation";

    public OnRegistrationCompleteEvent(String email, String token, String appUrl, Locale locale) {
        super(email);
        this.email = email;
        this.token = token;
        this.appUrl = appUrl;
        this.locale = locale;
    }
}
