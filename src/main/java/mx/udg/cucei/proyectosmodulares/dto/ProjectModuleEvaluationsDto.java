package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ProjectModuleEvaluationsDto(
        int projectId,
        int projectModuleId,
        String moduleName,
        List<EvaluationDto> evaluations
) {}
