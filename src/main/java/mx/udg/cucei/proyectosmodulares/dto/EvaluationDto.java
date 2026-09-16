package mx.udg.cucei.proyectosmodulares.dto;

import java.math.BigDecimal;

public record EvaluationDto(
        String userId,
        String userName,
        BigDecimal score
) {}
