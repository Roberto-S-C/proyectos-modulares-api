package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

public record CreateModuleEvaluationDto(
        @Positive
        int projectModuleId,
        @Positive
        int moduleQuestionId,
        @Min(1)
        @Max(5)
        int score
) {}
