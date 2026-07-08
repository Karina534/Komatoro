package org.project.komatoroidentity.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record Login(
        @NotBlank(message = "{validation.not_blank}")
        @Email(message = "{validation.email}")
        String email,

        @NotBlank(message = "{validation.not_blank}")
        String password
) {
}
