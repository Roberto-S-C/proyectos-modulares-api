package mx.udg.cucei.proyectosmodulares.dto;

import java.math.BigDecimal;

public record ProjectModuleScoreDto(
        int projectId,
        int projectModuleId,
        String moduleName,
        BigDecimal score
) {}
