package org.project.komatoroidentity.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.project.komatoroidentity.model.Role;

public record Registration(
        @NotBlank(message = "{validation.not_blank}")
        @Size(min = 2, max = 50, message = "{validation.size.between}")
        @Pattern(regexp = "^[a-zA-Zа-яА-Я0-9_-]+$", message = "{validation.username.pattern}")
        String username,

        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{6,}$",
                message = "{validation.password.pattern}")
        @NotBlank(message = "{validation.not_blank}")
        @Size(min = 6, max = 50, message = "{validation.size.between}")
        String password,

        @NotBlank(message = "{validation.not_blank}")
        @Email(message = "{validation.email}")
        String email,

        @NotNull(message = "{validation.not_null}")
        Role role
) {
}
