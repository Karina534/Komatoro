package org.example.komatoro.dto.response.user;

import java.io.InputStream;

public record PhotoDTO(
        String contentType,
        InputStream inputStream
) {
}
