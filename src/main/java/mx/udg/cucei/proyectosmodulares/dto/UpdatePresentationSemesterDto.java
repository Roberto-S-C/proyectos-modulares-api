package mx.udg.cucei.proyectosmodulares.dto;

import java.time.LocalDate;

// Either date can be sent on its own, the one left out keeps its current value.
public record UpdatePresentationSemesterDto(
        LocalDate preevaluationDate,
        LocalDate evaluationDate
) {}
