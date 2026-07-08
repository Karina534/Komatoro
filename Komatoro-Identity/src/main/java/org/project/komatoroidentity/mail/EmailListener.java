package org.project.komatoroidentity.mail;

import lombok.RequiredArgsConstructor;

import org.project.komatoroidentity.mail.event.OnChangeEmailEvent;
import org.project.komatoroidentity.mail.event.OnRegistrationCompleteEvent;
import org.project.komatoroidentity.mail.event.OnResendEmailTokenEvent;
import org.project.komatoroidentity.service.IMailNotificationService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@RequiredArgsConstructor
@Component
public class EmailListener {

    private final IMailNotificationService notificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApplicationEvent(OnRegistrationCompleteEvent event) {
        this.notificationService.sendConfirmEmail(event.getEmail(), event.getToken(), event.getAppUrl(), event.getLocale(), event.getSubject());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApplicationEvent(OnResendEmailTokenEvent event) {
        this.notificationService.sendConfirmEmail(event.getEmail(), event.getToken(), event.getAppUrl(), event.getLocale(), event.getSubject());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApplicationEvent(OnChangeEmailEvent event) {
        this.notificationService.sendConfirmEmail(event.getEmail(), event.getToken(), event.getAppUrl(), event.getLocale(), event.getSubject());
    }
}
