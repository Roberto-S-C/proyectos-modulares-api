package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import mx.udg.cucei.proyectosmodulares.enums.ModulePreevaluationProgress;
import mx.udg.cucei.proyectosmodulares.enums.ModulePreevaluationStatus;

public record AddPreevaluationDto(
        @Positive
        int projectModuleId,
        @NotNull
        ModulePreevaluationStatus status,
        // Only required when status is PRESENTE; NP doesn't record a progress value.
        ModulePreevaluationProgress progress
) {}

