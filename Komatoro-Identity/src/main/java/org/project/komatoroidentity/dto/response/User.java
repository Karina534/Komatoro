package org.project.komatoroidentity.dto.response;

import org.project.komatoroidentity.model.Role;

import java.time.Instant;

public record User(
        Long id,
        String username,
        String email,
        Role role,
        Instant createdAt,
        boolean verified
) {
}
