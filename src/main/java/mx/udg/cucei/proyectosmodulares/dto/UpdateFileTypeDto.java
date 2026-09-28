package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateFileTypeDto(
        @NotBlank
        @Size(max = 100)
        String name,

        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "^[a-zA-Z0-9.+-]+/[a-zA-Z0-9.+-]+$", message = "must be a valid mime type")
        String format
) {}
