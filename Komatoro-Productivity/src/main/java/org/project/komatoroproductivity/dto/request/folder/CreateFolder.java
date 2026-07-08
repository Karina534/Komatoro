package org.project.komatoroproductivity.dto.request.folder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateFolder(
        @NotBlank(message = "{validation.not_blank}")
        @Size(max = 25, message = "{validation.size.max}")
        String title,

        @Size(max = 25, message = "{validation.size.max}")
        String color
) {
}
