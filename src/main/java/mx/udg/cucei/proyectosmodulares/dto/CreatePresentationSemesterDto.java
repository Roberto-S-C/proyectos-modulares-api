package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreatePresentationSemesterDto(
        @NotBlank
        @Pattern(regexp = "^\\d{4}[AB]$", message = "must look like 2026A or 2026B")
        String semester,

        @NotBlank
        String preevaluationDate,

        @NotBlank
        String evaluationDate
) {}
