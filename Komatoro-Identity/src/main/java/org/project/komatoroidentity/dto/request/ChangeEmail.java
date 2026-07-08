package org.project.komatoroidentity.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ChangeEmail(
        @NotBlank(message = "{validation.not_blank}")
        @Email(message = "{validation.email}")
        String newEmail,
        @NotBlank(message = "{validation.not_blank}")
        String password
) {
}
