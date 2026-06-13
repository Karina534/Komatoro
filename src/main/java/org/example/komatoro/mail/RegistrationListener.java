package org.example.komatoro.mail;

import lombok.RequiredArgsConstructor;
import org.example.komatoro.service.IMailVerificationService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@RequiredArgsConstructor
@Component
public class RegistrationListener {

    private final IMailVerificationService mailVerificationService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApplicationEvent(OnRegistrationCompleteEvent event) {
        System.out.println("Listener for sanding email");
        this.mailVerificationService.confirmRegistration(event.getEmail(), event.getAppUrl(), event.getLocale());
    }
}
