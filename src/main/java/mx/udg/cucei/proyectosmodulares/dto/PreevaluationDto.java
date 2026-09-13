package mx.udg.cucei.proyectosmodulares.dto;

import mx.udg.cucei.proyectosmodulares.enums.ModulePreevaluationStatus;

public record PreevaluationDto(
        int id,
        String progress,
        ModulePreevaluationStatus status,
        AccountDto evaluator
) {}