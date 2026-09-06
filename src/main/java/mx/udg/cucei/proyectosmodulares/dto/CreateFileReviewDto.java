package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mx.udg.cucei.proyectosmodulares.enums.FileReviewStatus;

public record CreateFileReviewDto(
        @NotBlank
        @Size(max = 200)
        String review,
        FileReviewStatus status
) {}

