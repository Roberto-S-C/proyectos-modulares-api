package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ProjectModulePreevaluationsDto(
        ProjectModuleDto module,
        List<PreevaluationDto> preevaluations
) {}

