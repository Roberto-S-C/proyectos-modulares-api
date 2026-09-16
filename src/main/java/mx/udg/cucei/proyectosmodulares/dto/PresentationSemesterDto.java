package mx.udg.cucei.proyectosmodulares.dto;

import java.time.LocalDate;

public record PresentationSemesterDto(
        int id,
        String semester,
        LocalDate date
) {}
