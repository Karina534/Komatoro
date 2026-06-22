package org.example.komatoro.dto.request.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO запроса для авторизации пользователя
 * @param email
 * @param password
 */
public record LoginUserDTORequest(
        @NotBlank(message = "{validation.not_blank}")
        @Email(message = "{validation.email}")
        String email,

        @NotBlank(message = "{validation.not_blank}")
        String password
) {
}
