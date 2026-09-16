package mx.udg.cucei.proyectosmodulares.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProjectEvaluationsDto(
        String projectName,
        String coverImageUrl,
        BigDecimal score,
        List<ProjectModuleScoreDto> moduleScores,
        List<String> evaluatorIds
) {}
