package org.example.komatoro.dto.request.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ChangeEmail(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String newEmail,
        @NotBlank(message = "Password is required")
        String password
) {
}
