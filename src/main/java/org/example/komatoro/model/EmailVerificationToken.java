package org.example.komatoro.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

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

    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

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

    public EmailVerificationToken(String token, Instant expiryAt, User user) {
        this.token = token;
        this.expiryAt = expiryAt;
        this.user = user;
    }

    public EmailVerificationToken(String token, User user) {
        this.token = token;
        this.user = user;
    }
}
