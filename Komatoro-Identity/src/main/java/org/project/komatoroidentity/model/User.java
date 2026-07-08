package org.project.komatoroidentity.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
@Getter
@ToString(exclude = {"password", "google_sub"})
@EqualsAndHashCode(exclude = {"password", "google_sub", "avatar", "overrideEmail", "provider"}, callSuper = false)
@Entity
@Table(name = "users")
public class User extends BaseEntity{
    @Setter
    @Column(name = "username", nullable = false)
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between {min} and {max} characters")
    private String username;

    @Setter
    @Column(name = "email", nullable = false, unique = true)
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @Setter
    @JsonIgnore
    @Column(name = "password", nullable = false)
    @Size(min = 6, max = 100, message = "Password must be between {min} and {max} characters")
    private String password;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role = Role.USER;

    @Setter
    @Column(name = "avatar")
    private String avatar;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Setter
    @Column(name = "verified", nullable = false)
    private boolean verified = false;

    @Setter
    @Column(name = "override_email", unique = true)
    private String overrideEmail;

    @Setter
    @Column(name = "google_sub", unique = true)
    private String googleSub;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "auth_provider")
    private AuthProvider provider = AuthProvider.LOCAL;

    public User() {
    }

    public User(String username, String email, String password, Role role) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    public User(String username, String email, String password, Role role, boolean verified, String googleSub, AuthProvider provider) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.role = role;
        this.verified = verified;
        this.googleSub = googleSub;
        this.provider = provider;
    }

    @PrePersist
    protected void onCreate(){
        if (this.createdAt == null){
            this.createdAt = Instant.now();
        }
    }
}

