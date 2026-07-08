package org.project.komatoroidentity.dto.response;

import java.io.InputStream;

public record Photo(
        String contentType,
        InputStream inputStream
) {
}
