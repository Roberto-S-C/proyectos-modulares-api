package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePreevaluationCommentDto(
        @NotBlank
        @Size(max = 500)
        String comment
) {}
