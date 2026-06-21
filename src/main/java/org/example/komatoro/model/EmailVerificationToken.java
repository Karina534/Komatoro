package org.example.komatoro.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;

import java.time.Instant;

@Data
@EqualsAndHashCode(exclude = {"user", "createdAt", "updatedAt"}, callSuper = false)
@Entity
@Table(name = "email_verification_tokens")
public class EmailVerificationToken extends BaseEntity {

    @Column(name = "token", nullable = false)
    private String token;

    @Column(name = "expiry_at", nullable = false)
    private Instant expiryAt;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private EmailTokenStatus status = EmailTokenStatus.PENDING;

    @Setter(AccessLevel.NONE)
    @Column(name = "purpose", nullable = false)
    @Enumerated(EnumType.STRING)
    private EmailTokenPurpose purpose;

    public EmailVerificationToken() {

    }

    @PrePersist
    protected void prePersist() {
        if (expiryAt == null) {
            expiryAt = Instant.now().plusSeconds(24 * 60); // по умолчанию токен действителен сутки
        }
        if (createdAt == null){
            createdAt = Instant.now();
        }
        if (updatedAt == null){
            updatedAt = Instant.now();
        }
    }

    @PreUpdate
    protected void preUpdate() {
        updatedAt = Instant.now();
    }

    public EmailVerificationToken(String token, Instant expiryAt, User user, EmailTokenPurpose purpose) {
        this.token = token;
        this.expiryAt = expiryAt;
        this.user = user;
        this.purpose = purpose;
    }
}
