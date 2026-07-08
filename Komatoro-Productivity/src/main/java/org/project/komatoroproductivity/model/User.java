package org.project.komatoroproductivity.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
@Table(name = "users")
public class User extends BaseEntity{
    @ToString.Include
    @Column(name = "original_id", unique = true, nullable = false)
    private Long originalId;

    @Setter
    @ToString.Include
    @Column(name = "email", nullable = false, unique = true)
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @Setter
    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Role role = Role.USER;

    @Setter
    @ToString.Include
    @Column(name = "verified", nullable = false)
    private boolean verified = false;
}
