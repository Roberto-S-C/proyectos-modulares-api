package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTemplateUploadDto(
        @NotBlank
        @Size(max = 150)
        String fileName,

        @Min(1)
        @Max(value = 10 * 1024 * 1024, message = "File can't be more than 10MB") // 10,485,760 bytes
        Long size,

        @NotBlank
        @Size(max = 100)
        String mimeType
) {}
