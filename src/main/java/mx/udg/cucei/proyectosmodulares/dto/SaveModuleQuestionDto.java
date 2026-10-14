package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveModuleQuestionDto(
        @NotBlank
        @Size(max = 250)
        String question
) {}
